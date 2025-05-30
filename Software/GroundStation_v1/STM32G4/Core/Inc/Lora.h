
#include "stdio.h"
#include "stdint.h"

//Command is case insensitive
//All commands have response;
//Command length never exceeds total 528 characters;
//One valid AT Command must end with '\n', "\r\n" is also valid;
//If command timeout feature is enabled, end '\n' will not be mandatory;
//<LF> means the newline character. <CR> means carriage return;
//Default UART configuration "9600, 8, n,1" (8 bits data, no parity, 1 

#define SIZE_OF_TX_QUEUE 10
#define SIZE_OF_RX_QUEUE 10

#define RX_BUFFER_SIZE 256
#define TX_BUFFER_SIZE 256
#define RESPONSE_TIMEOUT_MS 100
//snprintf(command, sizeof(command), "AT+TEST=RFCFG,%lu,7,125,0,0,14,1,0,0\r\n", frequency);

typedef struct {
    uint32_t freq;        // Frequency in Hz
    uint8_t sf;           // Spreading Factor (e.g., 7-12)
    uint16_t bw;          // Bandwidth (kHz): 125, 250, 500
    uint8_t cr;           // Coding Rate (0-3)
    uint8_t ldro;         // Low Data Rate Optimization
    uint8_t pwr;          // Transmit Power (dBm)
    uint8_t prlen;        // Preamble Length
    uint8_t iq;           // IQ Inversion (0 or 1)
    uint8_t crc;          // CRC Enable (0 or 1)
} Lora_config;


typedef struct {
    uint8_t initialized;
    uint8_t joined;
    char rx_buffer[RX_BUFFER_SIZE];
    uint16_t rx_index;
    Lora_config cfg;
} Lora;



typedef struct {
    const char *command;        // AT command string (e.g., "+JOIN")
    void (*handler)(char *params, char *response); // Function pointer to handle the command
} AT_Command_t;

extern Lora lora;

void Lora_init(Lora *lora);
void Lora_Denit(Lora *lora);
void Lora_Reset(Lora * lora);


