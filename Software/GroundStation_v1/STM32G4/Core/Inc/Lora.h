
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
typedef struct Lora {
    uint8_t dupa;
} Lora;

typedef struct {
    const char *command;        // AT command string (e.g., "+JOIN")
    void (*handler)(char *params, char *response); // Function pointer to handle the command
} AT_Command_t;

extern Lora lora;

void Lora_init(Lora *lora);
void Lora_Denit(Lora *lora);
void Lora_Reset(Lora * lora);
