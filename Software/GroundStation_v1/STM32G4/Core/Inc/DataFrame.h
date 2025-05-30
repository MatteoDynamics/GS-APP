#pragma once

#define LORA_FRAME_SIZE 256  // Align with main.h
#define I2C_BUFFER_SIZE 2    // Already matches main.h
#define BUFFER_SIZE 256
extern uint8_t pcRxBuffer[LORA_FRAME_SIZE];
extern uint8_t loraRxBuffer[LORA_FRAME_SIZE];
extern uint8_t txBuffer[LORA_FRAME_SIZE];

typedef struct {
    uint8_t data[LORA_FRAME_SIZE];
    uint32_t length;
    UART_HandleTypeDef *huart;
} TxData_t;

typedef struct {
    UART_HandleTypeDef *huart;
    uint8_t *buffer;
    uint32_t rxCount;
} RxData_t;

typedef struct {
    uint8_t sw_leds_status[I2C_BUFFER_SIZE];
} UtilityData_t;
