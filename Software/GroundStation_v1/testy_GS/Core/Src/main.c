#include "stm32f7xx.h"
#include "stm32f7xx_hal.h"
#include "cmsis_os2.h"
#include <string.h>
#include <stdio.h>

// UART handles
UART_HandleTypeDef huart6; // For LoRa module (e.g., E5)
UART_HandleTypeDef huart1; // For PC communication

// LoRa configuration structure
typedef struct {
    uint32_t freq;  // Frequency in Hz
    uint8_t sf;     // Spreading Factor
    uint16_t bw;    // Bandwidth in kHz
    uint16_t txpr;  // TX Preamble length
    uint16_t rxpr;  // RX Preamble length
    uint8_t pwr;    // Power in dBm
    uint8_t crc;    // CRC enable/disable
    uint8_t iq;     // IQ normal/inverted
    uint8_t net;    // Network mode (ON/OFF)
} LoRa_Config;

// Global LoRa configuration
LoRa_Config lora = {
    .freq  = 869525000, // Frequency in Hz (Europe)
    .sf    = 7,         // Spreading Factor (SF7)
    .bw    = 250,       // Bandwidth in kHz (BW250K)
    .txpr  = 8,         // TX Preamble length
    .rxpr  = 8,         // RX Preamble length
    .pwr   = 14,        // Power in dBm
    .crc   = 1,         // CRC enabled (CRC:ON)
    .iq    = 0,         // IQ normal (IQ:OFF)
    .net   = 0          // Network mode OFF (NET:OFF)
};




// Task attributes
const osThreadAttr_t lora_setup_task_attr = {
    .name = "LoRa_Setup_Task",
    .stack_size = 256 * 4, // 1024 bytes stack
    .priority = osPriorityNormal
};

// Function prototypes
void SystemClock_Config(void);
void MX_GPIO_Init(void);
void MX_UART6_Init(void);
void MX_UART1_Init(void);
void Setup_LoRa_Task(void *argument);
uint8_t Lora_SendCommand(const char *command, char *response, uint32_t timeout);
void Toggle_Diagnostic_LED(void);
void Error_Handler(void);



// Diagnostic LED (using PI1 on STM32F746G-Discovery)
void Toggle_Diagnostic_LED(void) {
    HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_1);
}

#define RESPONSE_TIMEOUT_MS 2000
#define RESPONSE_BUFFER_SIZE 512 // Per-command response buffer
#define MAX_RESPONSES 5 // Number of commands (AT+MODE=TEST, AT+TEST?, AT+TEST=RFCFG, AT+TEST=TXLRPKT, AT+TEST=TXLRSTR)

// Global response storage
char response_storage[MAX_RESPONSES][RESPONSE_BUFFER_SIZE]; // Array to store responses
uint8_t response_count = 0; // Track number of stored responses

// Function to send command via USART6 and store response
uint8_t Lora_SendCommand(const char *command, char *response, uint32_t timeout) {
    // Clear UART receive buffer
    __HAL_UART_FLUSH_DRREGISTER(&huart6);
    while (__HAL_UART_GET_FLAG(&huart6, UART_FLAG_RXNE) == SET) {
        uint8_t dummy;
        HAL_UART_Receive(&huart6, &dummy, 1, 10);
    }

    // Send command
    if (HAL_UART_Transmit(&huart6, (uint8_t*)command, strlen(command), timeout) != HAL_OK) {
        strcpy(response, "UART TX Error\r\n");
        if (response_count < MAX_RESPONSES) {
            strncpy(response_storage[response_count], response, RESPONSE_BUFFER_SIZE - 1);
            response_storage[response_count][RESPONSE_BUFFER_SIZE - 1] = '\0';
            response_count++;
        }
        return 0;
    }

    // Receive response
    uint32_t start = HAL_GetTick();
    uint32_t bytes_received = 0;
    while (bytes_received < RESPONSE_BUFFER_SIZE - 1) {
        if (HAL_UART_Receive(&huart6, (uint8_t*)response + bytes_received, 1, 100) == HAL_OK) {
            bytes_received++;
            if (bytes_received >= 2 && response[bytes_received - 2] == '\r' && response[bytes_received - 1] == '\n') {
                break;
            }
        }
        if (HAL_GetTick() - start >= timeout) {
            response[bytes_received] = '\0';
            strcpy(response, "Timeout\r\n");
            break;
        }
    }
    response[bytes_received] = '\0';

    // Store response
    if (response_count < MAX_RESPONSES) {
        strncpy(response_storage[response_count], response, RESPONSE_BUFFER_SIZE - 1);
        response_storage[response_count][RESPONSE_BUFFER_SIZE - 1] = '\0';
        response_count++;
    }

    return bytes_received > 0 ? 1 : 0;
}

// Setup LoRa task (runs every ~2 seconds)
void Setup_LoRa_Task(void *argument) {
    (void)argument;
    char command[256];
    char response[256];
    Lora_SendCommand("AT+MODE=TEST\r\n", response, RESPONSE_TIMEOUT_MS);
        HAL_UART_Transmit(&huart1, (uint8_t*)"CMD: AT+MODE=TEST\r\n", 19, 100);
        Toggle_Diagnostic_LED();;
        osDelay(100);

        HAL_UART_Transmit(&huart1, (uint8_t*)"RESP: ", 6, 100);
            HAL_UART_Transmit(&huart1, (uint8_t*)response, strlen(response), 100);
           HAL_UART_Transmit(&huart1, (uint8_t*)"\r\n", 2, 100);
    for (;;) {
        // Reset PI1 to off
        HAL_GPIO_WritePin(GPIOI, GPIO_PIN_1, GPIO_PIN_RESET);
        HAL_UART_Transmit(&huart1, (uint8_t*)"Starting LoRa Config\r\n", 22, 100);

        // Clear response storage
        response_count = 0;
        memset(response_storage, 0, sizeof(response_storage));

        // Set TEST mode

        // Check RF configuration
        Lora_SendCommand("AT+TEST?\r\n", response, RESPONSE_TIMEOUT_MS);
        HAL_UART_Transmit(&huart1, (uint8_t*)"CMD: AT+TEST?\r\n", 15, 100);
        Toggle_Diagnostic_LED();
        osDelay(100);

        HAL_UART_Transmit(&huart1, (uint8_t*)"RESP: ", 6, 100);
            HAL_UART_Transmit(&huart1, (uint8_t*)response, strlen(response), 100);
           HAL_UART_Transmit(&huart1, (uint8_t*)"\r\n", 2, 100);


        const char* command = "AT+TEST=RFCFG,869.525,7,250,8,8,20,ON,OFF,OFF\r\n";

HAL_UART_Transmit(&huart1, (uint8_t*)"CMD: ", 5, 100);
HAL_UART_Transmit(&huart1, (uint8_t*)command, strlen(command), 100);

Lora_SendCommand(command, response, RESPONSE_TIMEOUT_MS);
Toggle_Diagnostic_LED();
osDelay(100);

HAL_UART_Transmit(&huart1, (uint8_t*)"RESP: ", 6, 100);
            HAL_UART_Transmit(&huart1, (uint8_t*)response, strlen(response), 100);
           HAL_UART_Transmit(&huart1, (uint8_t*)"\r\n", 2, 100);

         // Set TEST mode
//Lora_SendCommand("AT+MODE=TEST\r\n", response, RESPONSE_TIMEOUT_MS);
    //    HAL_UART_Transmit(&huart1, (uint8_t*)"CMD: AT+MODE=TEST\r\n", 19, 100);
   //     Toggle_Diagnostic_LED();
    //    osDelay(200);

        // Configure RF parameters
   //     sprintf(command, "AT+TEST=RFCFG,%lu,%d,%d,%d,%d,%d,%d,%d,%d\r\n", 
   //             lora.freq, lora.sf, lora.bw, lora.txpr, lora.rxpr, lora.pwr, 
   //             lora.crc, lora.iq, lora.net);
   //     HAL_UART_Transmit(&huart1, (uint8_t*)"CMD: ", 5, 100);
   //     HAL_UART_Transmit(&huart1, (uint8_t*)command, strlen(command), 100);
   //     Lora_SendCommand(command, response, RESPONSE_TIMEOUT_MS);
    //    Toggle_Diagnostic_LED();
   //     osDelay(200);

        // Send HEX format packet
        Lora_SendCommand("AT+TEST=TXLRPKT,\"01080110c0c40718d23d25cdcc6c402de8d9224235120394c23d000000414500207a444d6666ca4150165dcdcccc3d65cdcc4c3e6d9a99993e70f50778f4078501efbeadde8d01000060409001b607980114a00115ad0166666640b501bebafecabd019a995940c50100004842cd0178563412d50133337340dd0121436587e00102ed010000c942f5016666a241fd010000bc4185020000c0418d0200507d4495029a9979409d02ddccbbaa\"\r\n", response, RESPONSE_TIMEOUT_MS);
        HAL_UART_Transmit(&huart1, (uint8_t*)"CMD: AT+TEST=TXLRPKT,\"00 AA 11 BB 22 CC\"\r\n", 42, 100);
       Toggle_Diagnostic_LED();
        osDelay(100);

        HAL_UART_Transmit(&huart1, (uint8_t*)"RESP: ", 6, 100);
            HAL_UART_Transmit(&huart1, (uint8_t*)response, strlen(response), 100);
           HAL_UART_Transmit(&huart1, (uint8_t*)"\r\n", 2, 100);

        // Send TEXT format packet
   //     Lora_SendCommand("AT+TEST=TXLRSTR,\"LoRaWAN Modem\"\r\n", response, RESPONSE_TIMEOUT_MS);
    //    HAL_UART_Transmit(&huart1, (uint8_t*)"CMD: AT+TEST=TXLRSTR,\"LoRaWAN Modem\"\r\n", 40, 100);
   //     Toggle_Diagnostic_LED();
//
        // Transmit stored responses to huart1
      //  for (uint8_t i = 0; i < response_count; i++) {
     //      HAL_UART_Transmit(&huart1, (uint8_t*)"RESP: ", 6, 100);
     //       HAL_UART_Transmit(&huart1, (uint8_t*)response_storage[i], strlen(response_storage[i]), 100);
     //      HAL_UART_Transmit(&huart1, (uint8_t*)"\r\n", 2, 100);
     //  }

        // End of cycle
        HAL_UART_Transmit(&huart1, (uint8_t*)"End of LoRa Config\r\n", 20, 100);
        osDelay(100); // Adjusted for ~2s cycle (4 x 200ms + execution time)
    }
}

// Error handler
void Error_Handler(void) {
    HAL_GPIO_WritePin(GPIOI, GPIO_PIN_1, GPIO_PIN_SET);
    HAL_UART_Transmit(&huart1, (uint8_t*)"Error Occurred\r\n", 16, 100);
    while (1) {
    }
}

int main(void) {
    // Initialize HAL
    HAL_Init();

    // Configure system clock
    SystemClock_Config();

    // Initialize GPIO
    MX_GPIO_Init();

    // Initialize USART6 (for LoRa module)
    MX_UART6_Init();

    // Initialize USART1 (for PC)
    MX_UART1_Init();

    // Disable TIM6 interrupt
    HAL_NVIC_DisableIRQ(TIM6_DAC_IRQn);
    HAL_NVIC_ClearPendingIRQ(TIM6_DAC_IRQn);

    // Initialize CMSIS-RTOS v2
    osStatus_t status = osKernelInitialize();
    if (status != osOK) {
        Error_Handler();
    }

    // Create LoRa setup task
    osThreadId_t setup_task = osThreadNew(Setup_LoRa_Task, NULL, &lora_setup_task_attr);
    if (setup_task == NULL) {
        Error_Handler();
    }

    // Start kernel
    status = osKernelStart();
    if (status != osOK) {
        Error_Handler();
    }

    // Should not reach here
    for (;;) {
    }
}

// System Clock Configuration
void SystemClock_Config(void) {
    RCC_OscInitTypeDef RCC_OscInitStruct = {0};
    RCC_ClkInitTypeDef RCC_ClkInitStruct = {0};

    __HAL_RCC_PWR_CLK_ENABLE();
    __HAL_PWR_VOLTAGESCALING_CONFIG(PWR_REGULATOR_VOLTAGE_SCALE1);

    RCC_OscInitStruct.OscillatorType = RCC_OSCILLATORTYPE_HSE;
    RCC_OscInitStruct.HSEState = RCC_HSE_ON;
    RCC_OscInitStruct.PLL.PLLState = RCC_PLL_ON;
    RCC_OscInitStruct.PLL.PLLSource = RCC_PLLSOURCE_HSE;
    RCC_OscInitStruct.PLL.PLLM = 25;
    RCC_OscInitStruct.PLL.PLLN = 400;
    RCC_OscInitStruct.PLL.PLLP = RCC_PLLP_DIV2;
    RCC_OscInitStruct.PLL.PLLQ = 8;
    if (HAL_RCC_OscConfig(&RCC_OscInitStruct) != HAL_OK) {
        Error_Handler();
    }

    RCC_ClkInitStruct.ClockType = RCC_CLOCKTYPE_HCLK | RCC_CLOCKTYPE_SYSCLK |
                                  RCC_CLOCKTYPE_PCLK1 | RCC_CLOCKTYPE_PCLK2;
    RCC_ClkInitStruct.SYSCLKSource = RCC_SYSCLKSOURCE_PLLCLK;
    RCC_ClkInitStruct.AHBCLKDivider = RCC_SYSCLK_DIV1;
    RCC_ClkInitStruct.APB1CLKDivider = RCC_HCLK_DIV4;
    RCC_ClkInitStruct.APB2CLKDivider = RCC_HCLK_DIV2;
    if (HAL_RCC_ClockConfig(&RCC_ClkInitStruct, FLASH_LATENCY_6) != HAL_OK) {
        Error_Handler();
    }
}

// GPIO Initialization
void MX_GPIO_Init(void) {
    __HAL_RCC_GPIOC_CLK_ENABLE();
    __HAL_RCC_GPIOI_CLK_ENABLE();
    __HAL_RCC_GPIOA_CLK_ENABLE();

    GPIO_InitTypeDef GPIO_InitStruct = {0};
    GPIO_InitStruct.Pin = GPIO_PIN_1;
    GPIO_InitStruct.Mode = GPIO_MODE_OUTPUT_PP;
    GPIO_InitStruct.Pull = GPIO_NOPULL;
    GPIO_InitStruct.Speed = GPIO_SPEED_FREQ_LOW;
    HAL_GPIO_Init(GPIOI, &GPIO_InitStruct);
}

// USART6 Initialization (for LoRa module)
void MX_UART6_Init(void) {
    __HAL_RCC_USART6_CLK_ENABLE();
    __HAL_RCC_GPIOC_CLK_ENABLE();

    GPIO_InitTypeDef GPIO_InitStruct = {0};
    GPIO_InitStruct.Pin = GPIO_PIN_6 | GPIO_PIN_7;
    GPIO_InitStruct.Mode = GPIO_MODE_AF_PP;
    GPIO_InitStruct.Pull = GPIO_NOPULL;
    GPIO_InitStruct.Speed = GPIO_SPEED_FREQ_VERY_HIGH;
    GPIO_InitStruct.Alternate = GPIO_AF8_USART6;
    HAL_GPIO_Init(GPIOC, &GPIO_InitStruct);

    huart6.Instance = USART6;
    huart6.Init.BaudRate = 9600;
    huart6.Init.WordLength = UART_WORDLENGTH_8B;
    huart6.Init.StopBits = UART_STOPBITS_1;
    huart6.Init.Parity = UART_PARITY_NONE;
    huart6.Init.Mode = UART_MODE_TX_RX;
    huart6.Init.HwFlowCtl = UART_HWCONTROL_NONE;
    huart6.Init.OverSampling = UART_OVERSAMPLING_16;
    if (HAL_UART_Init(&huart6) != HAL_OK) {
        Error_Handler();
    }
}

// USART1 Initialization (for PC communication)
void MX_UART1_Init(void) {
    __HAL_RCC_USART1_CLK_ENABLE();
    __HAL_RCC_GPIOA_CLK_ENABLE();

    GPIO_InitTypeDef GPIO_InitStruct = {0};
    GPIO_InitStruct.Pin = GPIO_PIN_9 | GPIO_PIN_10;
    GPIO_InitStruct.Mode = GPIO_MODE_AF_PP;
    GPIO_InitStruct.Pull = GPIO_NOPULL;
    GPIO_InitStruct.Speed = GPIO_SPEED_FREQ_VERY_HIGH;
    GPIO_InitStruct.Alternate = GPIO_AF7_USART1;
    HAL_GPIO_Init(GPIOA, &GPIO_InitStruct);

    huart1.Instance = USART1;
    huart1.Init.BaudRate = 9600;
    huart1.Init.WordLength = UART_WORDLENGTH_8B;
    huart1.Init.StopBits = UART_STOPBITS_1;
    huart1.Init.Parity = UART_PARITY_NONE;
    huart1.Init.Mode = UART_MODE_TX_RX;
    huart1.Init.HwFlowCtl = UART_HWCONTROL_NONE;
    huart1.Init.OverSampling = UART_OVERSAMPLING_16;
    if (HAL_UART_Init(&huart1) != HAL_OK) {
        Error_Handler();
    }
}