#pragma once
#include "stdio.h"

#define BUFFER_SIZE 256
#define MAX_TX_SIZE 256

extern uint8_t pcRxBuffer[BUFFER_SIZE];
extern uint8_t loraRxBuffer[BUFFER_SIZE];
extern uint8_t txBuffer[MAX_TX_SIZE];

typedef struct {
    uint8_t data[MAX_TX_SIZE];
    uint32_t length;
    UART_HandleTypeDef *huart;
} TxData_t;

typedef struct {
    UART_HandleTypeDef *huart;
    uint8_t *buffer;
    uint32_t rxCount;
} RxData_t;