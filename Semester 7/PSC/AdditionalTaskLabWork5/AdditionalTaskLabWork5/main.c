#include <avr/io.h>
#include <avr/interrupt.h>
#include <stdint.h>

volatile uint8_t x = 0;
volatile uint8_t y = 0;

volatile uint8_t previousState;

ISR(PCINT1_vect)
{
	uint8_t currentState = PINC;

	// PC2: восходящий фронт
	if (!(previousState & (1 << PC2)) &&
	(currentState & (1 << PC2))) {
		x++;
		PORTB ^= (1 << PB0);
	}

	// PC3: спадающий фронт
	if ((previousState & (1 << PC3)) &&
	!(currentState & (1 << PC3))) {
		y++;
		PORTB ^= (1 << PB1);
	}

	previousState = currentState;
}

int main(void)
{
	// PC2, PC3 — входы
	DDRC &= ~((1 << PC2) | (1 << PC3));

	// Внутренние подтягивающие резисторы
	PORTC |= (1 << PC2) | (1 << PC3);

	// PB0 (D8), PB1 (D9) — выходы
	DDRB |= (1 << PB0) | (1 << PB1);
	PORTB &= ~((1 << PB0) | (1 << PB1));

	// Запоминаем исходное состояние входов
	previousState = PINC;

	// Разрешаем прерывания только на PC2 и PC3
	PCMSK1 = (1 << PCINT10) | (1 << PCINT11);

	// Разрешаем группу PCINT1
	PCICR |= (1 << PCIE1);

	// Сбрасываем старый флаг прерывания
	PCIFR = (1 << PCIF1);

	// Глобальное разрешение прерываний
	sei();

	while (1) {
		// Основная программа ничего не делает
	}
}
