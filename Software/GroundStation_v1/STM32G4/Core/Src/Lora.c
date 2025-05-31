#include "../Inc/Lora.h"
#include "string.h"
#include "../Inc/usart.h"
#include "FreeRTOS.h"
#include "task.h"
#include "../Inc/main.h"
#include "cmsis_os.h"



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




AT_Command_t at_commands[] = {
    {"AT+ TEST", handle_test},
    {"AT+ MODE", handle_mode},
    {NULL, NULL}
};

void Lora_Send()
{

}


void Lora_Init(void) {
    lora.initialized = 0;
    lora.joined = 0;
    lora.test_mode = 0;
    lora.rx_index = 0;
    char command[128] = {0};
    memset(lora.rx_buffer, 0, RX_BUFFER_SIZE);
    char response[RX_BUFFER_SIZE] = {0};

    // ✅ Set default RF config parameters
    lora.cfg.freq  = 868 000 000;  // Example frequency (Europe)
    lora.cfg.sf    = 7;          // Spreading Factor
    lora.cfg.bw    = 125;        // Bandwidth in kHz
    lora.cfg.cr    = 0;          // Coding Rate (4/5)
    lora.cfg.ldro  = 0;          // Low Data Rate Optimization
    lora.cfg.pwr   = 14;         // Power in dBm
    lora.cfg.prlen = 1;          // Preamble length
    lora.cfg.iq    = 0;          // IQ normal
    lora.cfg.crc   = 0;          // CRC disabled

    if (!Lora_SendCommand("AT\r\n", response, RESPONSE_TIMEOUT_MS)) return;
    if (!strstr(response, "+OK")) return;

    if (!Lora_SendCommand("AT+ MODE=TEST\r\n", response, RESPONSE_TIMEOUT_MS)) return;
    if (!strstr(response, "+OK")) return;
    

    // ✅ Use lora.cfg here, not cfg
    sprintf(command,
        "AT+ TEST=RFCFG,%lu,%d,%d,%d,%d,%d,%d,%d,%d\r\n", 
        lora.cfg.freq, lora.cfg.sf, lora.cfg.bw, lora.cfg.cr,
        lora.cfg.ldro, lora.cfg.pwr, lora.cfg.prlen,
        lora.cfg.iq, lora.cfg.crc);

    if (!Lora_SendCommand(command, response, RESPONSE_TIMEOUT_MS)) return;
    if (!strstr(response, "+OK")) return;
    if (!Lora_SendCommand("AT+ TEST= RXLRPKT\r\n", response, RESPONSE_TIMEOUT_MS)) return; // continous rx mode
    lora.initialized = 1;
    lora.test_mode = 1;

    HAL_UART_Receive_IT(&huart1, &rx_data, 1);
}
uint8_t Lora_set_rx_continous()
{
    char response[RX_BUFFER_SIZE] = {0};
    if (!Lora_SendCommand("AT+ TEST= RXLRPKT\r\n", response, RESPONSE_TIMEOUT_MS)) return;
}


uint8_t Lora_SendCommand(char *cmd, char *response, uint32_t timeout) {
    // Clear response buffer
    memset(response, 0, RX_BUFFER_SIZE);

    // Send command over UART
    HAL_UART_Transmit(&huart1, (uint8_t *)cmd, strlen(cmd), 100);

    // Wait for response from RxQueue
    RxData_t rxData;
    TickType_t start = xTaskGetTickCount();
    if (xQueueReceive(RxQueue, &rxData, pdMS_TO_TICKS(timeout)) == pdTRUE) {
        if (rxData.huart->Instance == huart1.Instance) {
            // Copy to response buffer
            strncpy(response, (char *)rxData.buffer, rxData.rxCount);
            response[rxData.rxCount] = '\0';

            // Transmit response to huart2 (blocking)
            //HAL_UART_Transmit(&huart2, (uint8_t *)response, strlen(response), 100);
            Lora_set_rx_continous()
            return 1; // Success (response received)
        }
    }
    strcpy(response, "ERROR: Timeout\r\n");
    return 0; // Timeout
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