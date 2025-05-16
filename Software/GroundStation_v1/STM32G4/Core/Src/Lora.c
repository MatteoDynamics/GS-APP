#include "../Inc/Lora.h"
#include "string.h"
#include "../Inc/usart.h"
#include "FreeRTOS.h"
#include "task.h"
#include "../Inc/main.h"
#include "cmsis_os.h"
#define RX_BUFFER_SIZE 256
#define TX_BUFFER_SIZE 256
#define RESPONSE_TIMEOUT_MS 100
uint32_t frequency = 867000000

typedef struct {
    uint8_t initialized;
    uint8_t joined;
    char rx_buffer[RX_BUFFER_SIZE];
    uint16_t rx_index;
} Lora;
// After enter test mode, user could enter LoRa packet continuous RX mode through RXLRPKTsub- command. Like below:
// AT+ TEST= RXLRPKT
// Command sequence to receive LoRa packet:
// // Set test mode
// AT+ MODE= TEST
// / / Query test mode, check RF configuration
// AT+TEST=?
// / / Set RF Configuration
// AT+ TEST= RFCFG,[FREQUENCY],[SF],[BANDWIDTH], [TXPR],[RXPR],[POW],[CRC],[IQ],[ NET]
// / / Enter RX continuous mode
// AT+ TEST= RXLRPKT
// Return: +TEST: LEN:250, RSSI:-106, SNR:10
// © 2008-2023 Seeed Technology Co., Ltd. All rights reserved. www .seeedstudio.com55 / 58
// +TEST: RX 404EA99000800A00089F6E770959

Lora lora;
static uint8_t rx_data;


void handle_join(char *params, char *response);
void handle_msg(char *params, char *response);
void handle_id(char *params, char *response);
void handle_mode(char *params, char *response);
void handle_key(char *params, char *response);
void handle_rx(char *params, char *response);

AT_Command_t at_commands[] = {
    {"+JOIN", handle_join},
    {"+MSG", handle_msg},
    {"+ID", handle_id},
    {"+MODE", handle_mode},
    {"+KEY", handle_key},
    {"+RX", handle_rx},
    AT+TEST
    {NULL, NULL}
};


void Lora_Init(void) {
    lora.initialized = 0;
    lora.joined = 0;
    lora.test_mode = 0;
    lora.rx_index = 0;
    char command[128] = {0};
    memset(lora.rx_buffer, 0, RX_BUFFER_SIZE);
    char response[RX_BUFFER_SIZE] = {0};
    if (!Lora_SendCommand("AT\r\n", response, RESPONSE_TIMEOUT_MS)) return;
    if (!strstr(response, "+OK")) return;
    if (!Lora_SendCommand("AT+MODE=TEST\r\n", response, RESPONSE_TIMEOUT_MS)) return;
    if (!strstr(response, "+OK")) return;
    snprintf(command, sizeof(command), "AT+TEST=RFCFG,%lu,7,125,0,0,14,1,0,0\r\n", frequency);
    if (!Lora_SendCommand(command, response, RESPONSE_TIMEOUT_MS)) return;
    if (!strstr(response, "+OK")) return;

    lora.initialized = 1;
    lora.test_mode = 1;
    HAL_UART_Receive_IT(&huart, &rx_data, 1);
}

uint8_t Lora_SendCommand(char *cmd, char *response, uint32_t timeout) {

    memset(lora.rx_buffer, 0, RX_BUFFER_SIZE);
    lora.rx_index = 0;

    HAL_UART_Transmit(&huart, (uint8_t *)cmd, strlen(cmd), HAL_MAX_DELAY);


    uint32_t start_time = HAL_GetTick();
    while (lora.rx_index < RX_BUFFER_SIZE - 1) {
        if (strstr(lora.rx_buffer, "+OK") || strstr(lora.rx_buffer, "+ERROR")) {
            strcpy(response, lora.rx_buffer);
            return 1;
        }
        if (HAL_GetTick() - start_time > timeout) {
            strcpy(response, "ERROR: Timeout\r\n");
            return 0;
        }
    }
    strcpy(response, "ERROR: Buffer overflow\r\n");
    return 0;
}

void HAL_UART_RxCpltCallback(UART_HandleTypeDef *huart) {
    if (huart == &huart) {
        if (lora.rx_index < RX_BUFFER_SIZE - 1) {
            lora.rx_buffer[lora.rx_index++] = rx_data;
            lora.rx_buffer[lora.rx_index] = '\0';
            if (strstr(lora.rx_buffer, "+RX")) {
            }
        }
        HAL_UART_Receive_IT(&huart, &rx_data, 1);
    }
}

void process_at_command(char *input, char *response) {
    if (strncmp(input, "AT", 2) != 0) {
        strcpy(response, "ERROR: Invalid AT command\r\n");
        return;
    }

    char *cmd_start = input + 2;
    char *params = strchr(cmd_start, '=');
    if (params) {
        *params = '\0';
        params++;
    }

    for (int i = 0; at_commands[i].command != NULL; i++) {
        if (strcmp(cmd_start, at_commands[i].command) == 0) {
            at_commands[i].handler(params, response);
            return;
        }
    }
    strcpy(response, "ERROR: Unknown command\r\n");
}

void handle_join(char *params, char *response) {
    if (!lora.initialized) {
        strcpy(response, "ERROR: Module not initialized\r\n");
        return;
    }
    char lora_cmd[] = "AT+JOIN\r\n";
    if (Lora_SendCommand(lora_cmd, response, RESPONSE_TIMEOUT_MS)) {
        if (strstr(response, "+OK")) {
            lora.joined = 1;
        }
    }
}

void handle_msg(char *params, char *response) {
    if (!lora.initialized || !lora.joined) {
        strcpy(response, "ERROR: Not initialized or not joined\r\n");
        return;
    }
    if (!params) {
        strcpy(response, "ERROR: Missing message\r\n");
        return;
    }
    char lora_cmd[TX_BUFFER_SIZE];
    snprintf(lora_cmd, sizeof(lora_cmd), "AT+MSG=%s\r\n", params);
    Lora_SendCommand(lora_cmd, response, RESPONSE_TIMEOUT_MS);
}

void handle_id(char *params, char *response) {
    if (!lora.initialized) {
        strcpy(response, "ERROR: Module not initialized\r\n");
        return;
    }
    char lora_cmd[TX_BUFFER_SIZE];
    if (params) {
        snprintf(lora_cmd, sizeof(lora_cmd), "AT+ID=%s\r\n", params);
    } else {
        strcpy(lora_cmd, "AT+ID\r\n");
    }
    Lora_SendCommand(lora_cmd, response, RESPONSE_TIMEOUT_MS);
}

void handle_mode(char *params, char *response) {
    if (!lora.initialized) {
        strcpy(response, "ERROR: Module not initialized\r\n");
        return;
    }
    char lora_cmd[TX_BUFFER_SIZE];
    if (params) {
        snprintf(lora_cmd, sizeof(lora_cmd), "AT+MODE=%s\r\n", params);
    } else {
        strcpy(lora_cmd, "AT+MODE\r\n");
    }
    Lora_SendCommand(lora_cmd, response, RESPONSE_TIMEOUT_MS);
}

void handle_key(char *params, char *response) {
    if (!lora.initialized) {
        strcpy(response, "ERROR: Module not initialized\r\n");
        return;
    }
    char lora_cmd[TX_BUFFER_SIZE];
    if (params) {
        snprintf(lora_cmd, sizeof(lora_cmd), "AT+KEY=%s\r\n", params);
    } else {
        strcpy(lora_cmd, "AT+KEY\r\n");
    }
    Lora_SendCommand(lora_cmd, response, RESPONSE_TIMEOUT_MS);
}

void handle_rx(char *params, char *response) {
    if (!lora.initialized || !lora.joined) {
        strcpy(response, "ERROR: Not initialized or not joined\r\n");
        return;
    }
    if (strstr(lora.rx_buffer, "+RX")) {
        strcpy(response, lora.rx_buffer);
        memset(lora.rx_buffer, 0, RX_BUFFER_SIZE);
        lora.rx_index = 0;
    } else {
        strcpy(response, "OK: No data received\r\n");
    }
}