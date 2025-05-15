#include "../Inc/Lora.h"
#include "string.h"
#include "../Inc/usart.h"
// Forward declarations of handler functions
void handle_join(char *params, char *response);
void handle_msg(char *params, char *response);

// Command table
AT_Command_t at_commands[] = {
    {"+JOIN", handle_join},
    {"+MSG", handle_msg},
    // Add more commands here
    {NULL, NULL} // Null terminator for the table
};
Lora lora; //CREATE GLOBAL VARIABLE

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
    // Send AT+JOIN to LoRa-E5
    char lora_cmd[] = "AT+JOIN\r\n";
    HAL_UART_Transmit(&huart, (uint8_t *)lora_cmd, strlen(lora_cmd), HAL_MAX_DELAY);

    // Wait for response from LoRa-E5 (simplified)
    // In practice, read response from UART and parse it
    strcpy(response, "OK\r\n"); // Example response
}

void handle_msg(char *params, char *response) {
    if (!params) {
        strcpy(response, "ERROR: Missing message\r\n");
        return;
    }

    // Send AT+MSG=<params> to LoRa-E5
    char lora_cmd[64];
    snprintf(lora_cmd, sizeof(lora_cmd), "AT+MSG=%s\r\n", params);
    HAL_UART_Transmit(&huart, (uint8_t *)lora_cmd, strlen(lora_cmd), HAL_MAX_DELAY);

    // Wait for response (simplified)
    strcpy(response, "OK\r\n");
}