#define _POSIX_C_SOURCE 200809L

#include <ctype.h>
#include <errno.h>
#include <limits.h>
#include <math.h>
#include <signal.h>
#include <stdbool.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <unistd.h>

#define ADC_DIR "/sys/bus/iio/devices/iio:device0"
#define PWM_CHIP "/sys/class/pwm/pwmchip9"
#define PWM_CHANNEL 0L
#define ADC_FULL_SCALE_V 1.8
#define DEFAULT_PWM_HZ 1000L
#define NS_PER_SECOND 1000000000L
#define SAMPLE_MS 20L
#define PRINT_EVERY 10U
#define MAX_AVERAGE 64
#define PATH_SIZE 512

typedef enum { LIVE, TEST, FIXED, RECORD } Mode;

typedef struct {
    const char *adc_dir;
    const char *pwm_chip;
    long adc_channel;
    long frequency;
    unsigned int samples;
    double gamma;
    bool calibrated;
    long raw_min;
    long raw_max;
    Mode mode;
    double fixed_duty_pct;
} Config;

typedef struct {
    const char *chip;
    char dir[PATH_SIZE];
    long period_ns;
    bool exported_here;
    bool configured;
} Pwm;

typedef struct {
    long buffer[MAX_AVERAGE];
    long long sum;
    unsigned int next;
    unsigned int used;
} Average;

typedef struct {
    long raw;
    double raw_average;
    double voltage_v;
    long duty_ns;
} Sample;

static volatile sig_atomic_t running = 1;

static void stop_program(int signal_number)
{
    (void)signal_number;
    running = 0;
}

static void wait_ms(long milliseconds)
{
    struct timespec remaining = {
        .tv_sec = milliseconds / 1000L,
        .tv_nsec = (milliseconds % 1000L) * 1000000L
    };
    while (running && nanosleep(&remaining, &remaining) < 0 && errno == EINTR) {
    }
}

static bool at_end(const char *text)
{
    while (isspace((unsigned char)*text)) {
        ++text;
    }
    return *text == '\0';
}

static bool parse_long(const char *text, long min, long max, long *value)
{
    char *end;
    errno = 0;
    long parsed = strtol(text, &end, 10);
    if (errno != 0 || end == text || !at_end(end) || parsed < min || parsed > max) {
        return false;
    }
    *value = parsed;
    return true;
}

static bool parse_double(const char *text, double *value)
{
    char *end;
    errno = 0;
    double parsed = strtod(text, &end);
    if (errno != 0 || end == text || !at_end(end) || !isfinite(parsed)) {
        return false;
    }
    *value = parsed;
    return true;
}

static int join_path(char path[PATH_SIZE], const char *dir, const char *attribute)
{
    int size = snprintf(path, PATH_SIZE, "%s/%s", dir, attribute);
    if (size < 0 || size >= PATH_SIZE) {
        fprintf(stderr, "Path too long: %s/%s\n", dir, attribute);
        return -1;
    }
    return 0;
}

static int read_text(const char *dir, const char *attribute, char text[64])
{
    char path[PATH_SIZE];
    if (join_path(path, dir, attribute) < 0) {
        return -1;
    }
    FILE *file = fopen(path, "r");
    if (file == NULL) {
        perror(path);
        return -1;
    }
    if (fgets(text, 64, file) == NULL) {
        if (running) {
            fprintf(stderr, "Cannot read a value from %s\n", path);
        }
        fclose(file);
        return -1;
    }
    if (fclose(file) == EOF) {
        perror(path);
        return -1;
    }
    return 0;
}

static int read_number(const char *dir, const char *attribute, long *value)
{
    char text[64];
    if (read_text(dir, attribute, text) < 0) {
        return -1;
    }
    if (!parse_long(text, 0, LONG_MAX, value)) {
        fprintf(stderr, "Invalid number in %s/%s\n", dir, attribute);
        return -1;
    }
    return 0;
}

static int write_text(const char *dir, const char *attribute, const char *value)
{
    char path[PATH_SIZE];
    if (join_path(path, dir, attribute) < 0) {
        return -1;
    }
    FILE *file = fopen(path, "w");
    if (file == NULL) {
        perror(path);
        return -1;
    }
    if (fputs(value, file) == EOF) {
        perror(path);
        fclose(file);
        return -1;
    }
    if (fclose(file) == EOF) {
        perror(path);
        return -1;
    }
    return 0;
}

static int write_number(const char *dir, const char *attribute, long value)
{
    char text[32];
    snprintf(text, sizeof(text), "%ld", value);
    return write_text(dir, attribute, text);
}

static int start_pwm(Pwm *pwm)
{
    char channel[32], period_path[PATH_SIZE];
    snprintf(channel, sizeof(channel), "pwm%ld", PWM_CHANNEL);
    if (join_path(pwm->dir, pwm->chip, channel) < 0 ||
        join_path(period_path, pwm->dir, "period") < 0) {
        return -1;
    }
    if (access(pwm->dir, F_OK) < 0) {
        if (errno != ENOENT) {
            perror(pwm->dir);
            return -1;
        }
        if (write_number(pwm->chip, "export", PWM_CHANNEL) < 0) {
            return -1;
        }
        pwm->exported_here = true;
    }
    for (int attempt = 0; attempt < 50 && running; ++attempt) {
        if (access(period_path, F_OK) == 0 || errno != ENOENT) {
            break;
        }
        wait_ms(10);
    }
    if (!running) {
        return 0;
    }
    long previous_period;
    if (read_number(pwm->dir, "period", &previous_period) < 0) {
        return -1;
    }

    // При смене периода старое duty_cycle может оказаться больше нового периода.
    // Для только что экспортированного канала period может ещё быть равен 0.
    if (previous_period > 0) {
        if (write_number(pwm->dir, "enable", 0) < 0) {
            return -1;
        }
        pwm->configured = true;
        if (write_number(pwm->dir, "duty_cycle", 0) < 0) {
            return -1;
        }
    }
    if (write_number(pwm->dir, "period", pwm->period_ns) < 0) {
        return -1;
    }
    pwm->configured = true;
    if (write_text(pwm->dir, "polarity", "normal") < 0 ||
        write_number(pwm->dir, "duty_cycle", 0) < 0) {
        return -1;
    }
    return running ? write_number(pwm->dir, "enable", 1) : 0;
}

static int stop_pwm(const Pwm *pwm)
{
    int result = 0;
    if (pwm->configured) {
        result |= write_number(pwm->dir, "duty_cycle", 0);
        result |= write_number(pwm->dir, "enable", 0);
    }
    if (pwm->exported_here) {
        result |= write_number(pwm->chip, "unexport", PWM_CHANNEL);
    }
    return result;
}

static double average_sample(Average *average, long raw, unsigned int size)
{
    // Кольцевой буфер: вычитаем старый отсчёт и добавляем новый.
    average->sum -= average->buffer[average->next];
    average->buffer[average->next] = raw;
    average->sum += raw;
    average->next = (average->next + 1U) % size;
    if (average->used < size) {
        ++average->used;
    }
    return (double)average->sum / average->used;
}

static int measure(const Config *config, const char *raw_attribute,
                   Average *average, const Pwm *pwm, Sample *sample)
{
    char scale_text[64];
    double scale_mv;
    if (read_number(config->adc_dir, raw_attribute, &sample->raw) < 0 ||
        read_text(config->adc_dir, "in_voltage_scale", scale_text) < 0) {
        return -1;
    }
    if (!parse_double(scale_text, &scale_mv) || scale_mv <= 0.0) {
        fprintf(stderr, "Invalid ADC scale in %s/in_voltage_scale\n", config->adc_dir);
        return -1;
    }

    // IIO отдаёт масштаб в мВ на отсчёт; напряжение выводим в вольтах.
    sample->raw_average = average_sample(average, sample->raw, config->samples);
    sample->voltage_v = sample->raw_average * (scale_mv / 1000.0);
    if (!isfinite(sample->voltage_v)) {
        fputs("ADC voltage out of range\n", stderr);
        return -1;
    }
    double k = config->calibrated
        ? (sample->raw_average - (double)config->raw_min) /
            (double)(config->raw_max - config->raw_min)
        : sample->voltage_v / ADC_FULL_SCALE_V;
    k = fmax(0.0, fmin(k, 1.0));
    sample->duty_ns = (long)((double)pwm->period_ns * pow(k, config->gamma));
    return 0;
}

static double duty_percent(const Pwm *pwm, long duty_ns)
{
    return 100.0 * (double)duty_ns / (double)pwm->period_ns;
}

static int run_live(const Config *config, const char *raw_attribute, const Pwm *pwm)
{
    Average average = {0};
    long last_duty = 0;
    unsigned int screen_counter = 0;
    while (running) {
        Sample sample;
        if (measure(config, raw_attribute, &average, pwm, &sample) < 0) {
            return -1;
        }
        if (sample.duty_ns != last_duty) {
            if (write_number(pwm->dir, "duty_cycle", sample.duty_ns) < 0) {
                return -1;
            }
            last_duty = sample.duty_ns;
        }
        if (screen_counter == 0 &&
            printf("raw=%4ld avg=%7.2f U=%.4f V duty=%6.2f%% (%ld ns)\n",
                   sample.raw, sample.raw_average, sample.voltage_v,
                   duty_percent(pwm, sample.duty_ns), sample.duty_ns) < 0) {
            return -1;
        }
        screen_counter = (screen_counter + 1U) % PRINT_EVERY;
        wait_ms(SAMPLE_MS);
    }
    return 0;
}

static int set_test_duty(const Pwm *pwm, double percent)
{
    long duty_ns = (long)((double)pwm->period_ns * (percent / 100.0));
    if (write_number(pwm->dir, "duty_cycle", duty_ns) < 0) {
        return -1;
    }
    return printf("duty=%6.2f%% (%ld ns)\n", duty_percent(pwm, duty_ns), duty_ns) < 0 ? -1 : 0;
}

static int run_test(const Pwm *pwm)
{
    for (int percent = 0; running && percent <= 100; percent += 25) {
        if (set_test_duty(pwm, percent) < 0) {
            return -1;
        }
        wait_ms(2000);
    }
    return 0;
}

static int run_fixed(const Config *config, const Pwm *pwm)
{
    if (set_test_duty(pwm, config->fixed_duty_pct) < 0) {
        return -1;
    }
    while (running) {
        wait_ms(200);
    }
    return 0;
}

static int run_record(const Config *config, const char *raw_attribute, const Pwm *pwm)
{
    const int positions[] = {0, 10, 20, 30, 40, 50, 60, 75, 90, 100};
    if (puts("position_pct,raw,raw_avg,voltage_v,duty_pct,duty_ns") < 0) {
        return -1;
    }
    for (size_t i = 0; running && i < sizeof(positions) / sizeof(positions[0]); ++i) {
        char input[64];
        fprintf(stderr, "Set the knob to about %d%% and press Enter: ", positions[i]);
        if (fgets(input, sizeof(input), stdin) == NULL) {
            if (running) {
                fputs("\nMeasurement stopped before all positions were recorded.\n", stderr);
                return -1;
            }
            break;
        }
        Average average = {0};
        Sample sample = {0};
        // Новое окно для каждой точки: отсчёты предыдущего положения не попадут в среднее.
        for (unsigned int j = 0; running && j < config->samples; ++j) {
            if (j > 0) {
                wait_ms(SAMPLE_MS);
            }
            if (running && measure(config, raw_attribute, &average, pwm, &sample) < 0) {
                return -1;
            }
        }
        if (running && (write_number(pwm->dir, "duty_cycle", sample.duty_ns) < 0 ||
            printf("%d,%ld,%.3f,%.6f,%.4f,%ld\n",
                   positions[i], sample.raw, sample.raw_average, sample.voltage_v,
                   duty_percent(pwm, sample.duty_ns), sample.duty_ns) < 0)) {
            return -1;
        }
    }
    return 0;
}

static void print_usage(const char *program)
{
    printf("Usage: %s [--test | --duty PCT | --record] [options]\n", program);
    puts("  No mode option     Follow the potentiometer continuously");
    puts("  --test             Show 0/25/50/75/100% for 2 s each");
    puts("  --duty PCT         Hold a fixed duty cycle (0-100%) until Ctrl+C");
    puts("  --record           Measure 10 positions on Enter; print CSV to stdout");
    puts("  --freq HZ          PWM frequency (default 1000)");
    puts("  --avg N            Average N ADC samples (1-64, default 1)");
    puts("  --range MIN MAX    Measured ADC endpoints for calibration");
    puts("  --gamma VALUE      Brightness exponent (0.1-10, default 1)");
    puts("  --adc-channel N    SARADC_IN0 or SARADC_IN1 (0 or 1, default 0)");
    printf("  --adc-dir PATH     IIO directory (default %s)\n", ADC_DIR);
    printf("  --pwm-chip PATH    PWM controller directory (default %s)\n", PWM_CHIP);
    puts("  --help             Show this help");
}

static int parse_options(int argc, char **argv, Config *config)
{
    for (int i = 1; i < argc; ++i) {
        const char *option = argv[i];
        if (strcmp(option, "--help") == 0) {
            return 1;
        }
        if (strcmp(option, "--test") == 0 || strcmp(option, "--record") == 0) {
            if (config->mode != LIVE) {
                return -1;
            }
            config->mode = strcmp(option, "--test") == 0 ? TEST : RECORD;
            continue;
        }
        if (i + 1 >= argc) {
            return -1;
        }

        const char *value = argv[++i];
        long count;
        if (strcmp(option, "--freq") == 0 &&
            parse_long(value, 1, 100000L, &config->frequency)) {
            continue;
        }
        if (strcmp(option, "--avg") == 0 && parse_long(value, 1, MAX_AVERAGE, &count)) {
            config->samples = (unsigned int)count;
        } else if (strcmp(option, "--range") == 0 && i + 1 < argc &&
                   parse_long(value, 0, INT_MAX, &config->raw_min) &&
                   parse_long(argv[++i], 1, INT_MAX, &config->raw_max) &&
                   config->raw_min < config->raw_max) {
            config->calibrated = true;
        } else if (strcmp(option, "--gamma") == 0 && parse_double(value, &config->gamma) &&
                   config->gamma >= 0.1 && config->gamma <= 10.0) {
            continue;
        } else if (strcmp(option, "--duty") == 0 && config->mode == LIVE &&
                   parse_double(value, &config->fixed_duty_pct) &&
                   config->fixed_duty_pct >= 0.0 && config->fixed_duty_pct <= 100.0) {
            config->mode = FIXED;
        } else if (strcmp(option, "--adc-channel") == 0 &&
                   parse_long(value, 0, 1, &config->adc_channel)) {
            continue;
        } else if (strcmp(option, "--adc-dir") == 0) {
            config->adc_dir = value;
        } else if (strcmp(option, "--pwm-chip") == 0) {
            config->pwm_chip = value;
        } else {
            fprintf(stderr, "Invalid option or value: %s\n", option);
            return -1;
        }
    }
    return 0;
}

int main(int argc, char **argv)
{
    Config config = {
        .adc_dir = ADC_DIR, .pwm_chip = PWM_CHIP,
        .frequency = DEFAULT_PWM_HZ, .samples = 1, .gamma = 1.0, .mode = LIVE
    };
    int arguments = parse_options(argc, argv, &config);
    if (arguments != 0) {
        print_usage(argv[0]);
        return arguments < 0 ? 2 : 0;
    }

    struct sigaction action = {0};
    action.sa_handler = stop_program;
    sigemptyset(&action.sa_mask);
    if (sigaction(SIGINT, &action, NULL) < 0 ||
        sigaction(SIGTERM, &action, NULL) < 0 || signal(SIGPIPE, SIG_IGN) == SIG_ERR) {
        perror("signal");
        return 1;
    }
    setvbuf(stdout, NULL, _IOLBF, 0);

    char raw_attribute[32];
    snprintf(raw_attribute, sizeof(raw_attribute), "in_voltage%ld_raw", config.adc_channel);
    Pwm pwm = { .chip = config.pwm_chip, .period_ns = NS_PER_SECOND / config.frequency };

    int result = start_pwm(&pwm);
    if (result == 0 && running) {
        fprintf(stderr, "PWM: %s, period=%ld ns. Stop: Ctrl+C.\n", pwm.dir, pwm.period_ns);
        switch (config.mode) {
            case LIVE: result = run_live(&config, raw_attribute, &pwm); break;
            case TEST: result = run_test(&pwm); break;
            case FIXED: result = run_fixed(&config, &pwm); break;
            case RECORD: result = run_record(&config, raw_attribute, &pwm); break;
        }
    }
    int cleanup = stop_pwm(&pwm);
    return cleanup < 0 || (running && result < 0) ? 1 : 0;
}
