#pragma once

#define LORA_FRAME_SIZE     256
#define I2C_BUFFER_SIZE       2 
#define BUFFER_SIZE         256

//PROTOBUFF COMMANDS
#define CMD_IGNITER         0xF0
#define CMD_DISCONNECT_1    0xF1
#define CMD_DISCONNECT_2    0xF2
#define CMD_DEPR_N2         0xF3
#define CMD_DEPR_N20        0xF4
#define CMD_FILL_N2         0xF5
#define CMD_FILL_N20        0xF6
#define CMD_MICHAL_GRZYB    0xF7

#define SETTINGS_PROTO      0x02

extern uint8_t pcRxBuffer[LORA_FRAME_SIZE];
extern uint8_t loraRxBuffer[LORA_FRAME_SIZE];
extern uint8_t txBuffer[LORA_FRAME_SIZE];

typedef enum {
    SW_0 = (1 << 0),
    SW_1 = (1 << 1),
    SW_2 = (1 << 2),
    SW_3 = (1 << 3),
    SW_4 = (1 << 4),
    SW_5 = (1 << 5),
    SW_6 = (1 << 6),
    SW_7 = (1 << 7),

    NUM_SWITCHES  // 👈 this will automatically be 8
} Switch_t;




#define LED_0  (1 << 0)  // 0x01
#define LED_1  (1 << 1)  // 0x02
#define LED_2  (1 << 2)  // 0x04
#define LED_3  (1 << 3)  // 0x08
#define LED_4  (1 << 4)  // 0x10
#define LED_5  (1 << 5)  // 0x20
#define LED_6  (1 << 6)  // 0x40
#define LED_7  (1 << 7)  // 0x80


#define NUM_SWITCHES 8
#define NUM_LEDS     8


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
    uint8_t sw_leds_status[I2C_BUFFER_SIZE]; // 0th byte is switches //1st byte is LEDs
} UtilityData_t;
