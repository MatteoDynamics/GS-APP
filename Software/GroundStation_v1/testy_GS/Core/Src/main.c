#include "stm32f7xx_hal.h"
#include "FreeRTOS.h"
#include "task.h"
#include "queue.h"
#include "semphr.h"
#include <string.h>

// UART handle
UART_HandleTypeDef huart1;

// DMA handles
DMA_HandleTypeDef hdma_usart1_rx;
DMA_HandleTypeDef hdma_usart1_tx;

// FreeRTOS handles
QueueHandle_t RxQueue;
QueueHandle_t TxQueue;
SemaphoreHandle_t txCompleteSemaphore;

// Buffer and size definitions
#define RX_BUFFER_SIZE 256
#define MAX_TX_SIZE 256

// Data structures for queues
typedef struct {
    UART_HandleTypeDef *huart;
    uint8_t buffer[RX_BUFFER_SIZE];
    uint16_t rxCount;
} RxData_t;

typedef struct {
    UART_HandleTypeDef *huart;
    uint8_t data[MAX_TX_SIZE];
    uint16_t length;
} TxData_t;

// Function prototypes
void SystemClock_Config(void);
void MX_GPIO_Init(void);
void MX_DMA_Init(void);
void MX_USART1_UART_Init(void);
void Disable_TIM6_Interrupt(void);
void RxTask(void *argument);
void TxTask(void *argument);
void LedTask(void *argument);

// UART1 IRQ Handler
void USART1_IRQHandler(void)
{
    uint32_t isrflags = READ_REG(huart1.Instance->ISR);
    uint32_t cr1its = READ_REG(huart1.Instance->CR1);

    if ((isrflags & USART_ISR_IDLE) && (cr1its & USART_CR1_IDLEIE)) {
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_1); // Toggle LED on interrupt start
        huart1.Instance->ICR = USART_ICR_IDLECF;
        uint16_t rxCount = RX_BUFFER_SIZE - __HAL_DMA_GET_COUNTER(&hdma_usart1_rx);

        HAL_UART_DMAStop(&huart1);

        RxData_t rxData;
        rxData.huart = &huart1;
        rxData.rxCount = rxCount;
        memcpy(rxData.buffer, huart1.pRxBuffPtr, rxCount);

        // Direct echo for testing
        HAL_UART_Transmit_DMA(&huart1, rxData.buffer, rxCount);

        xQueueSendFromISR(RxQueue, &rxData, NULL);

        HAL_UART_Receive_DMA(&huart1, huart1.pRxBuffPtr, RX_BUFFER_SIZE);
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_1); // Toggle LED on interrupt end
    }

    HAL_UART_IRQHandler(&huart1);
}

// DMA TX complete callback
void HAL_UART_TxCpltCallback(UART_HandleTypeDef *huart)
{
    if (huart->Instance == USART1) {
        BaseType_t xHigherPriorityTaskWoken = pdFALSE;
        xSemaphoreGiveFromISR(txCompleteSemaphore, &xHigherPriorityTaskWoken);
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_1); // Toggle LED on semaphore give
        portYIELD_FROM_ISR(xHigherPriorityTaskWoken);
    }
}

// RxTask: Process received data and forward to TxQueue
void RxTask(void *argument)
{
    RxData_t rxData;
    TxData_t txData;
    uint8_t tempBuffer[RX_BUFFER_SIZE];

    while (1) {
        if (xQueueReceive(RxQueue, &rxData, portMAX_DELAY) == pdPASS) {
            if (rxData.rxCount <= RX_BUFFER_SIZE) {
                memcpy(tempBuffer, rxData.buffer, rxData.rxCount);
                if (rxData.rxCount <= MAX_TX_SIZE) {
                    txData.huart = &huart1;
                    memcpy(txData.data, tempBuffer, rxData.rxCount);
                    txData.length = rxData.rxCount;
                    xQueueSend(TxQueue, &txData, portMAX_DELAY);
                }
            }
        }
    }
}

// TxTask: Transmit data from TxQueue using DMA
void TxTask(void *argument)
{
    TxData_t txData;

    while (1) {
        if (xQueueReceive(TxQueue, &txData, portMAX_DELAY) == pdPASS) {
            HAL_StatusTypeDef status = HAL_UART_Transmit_DMA(txData.huart, txData.data, txData.length);
            if (status == HAL_OK) {
                // Wait for TX completion with a timeout
                if (xSemaphoreTake(txCompleteSemaphore, portMAX_DELAY) == pdTRUE) {
                    HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_1); // Toggle LED on semaphore take
                } else {
                    // Timeout occurred, handle error
                    HAL_GPIO_WritePin(GPIOI, GPIO_PIN_1, GPIO_PIN_SET); // Set LED on to indicate error
                }
            } else {
                // Handle transmission error
                HAL_GPIO_WritePin(GPIOI, GPIO_PIN_1, GPIO_PIN_SET); // Set LED on to indicate error
            }
        }
    }
}

// LedTask: Periodic blinking of the green LED
void LedTask(void *argument)
{
    while (1) {
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_1); // Toggle green LED (PI1)
        vTaskDelay(pdMS_TO_TICKS(500));        // Delay 500 ms
    }
}

// Disable TIM6 interrupt
void Disable_TIM6_Interrupt(void)
{
    HAL_NVIC_DisableIRQ(TIM6_DAC_IRQn);
    __HAL_RCC_TIM6_CLK_ENABLE();
    TIM6->CR1 &= ~TIM_CR1_CEN;
    TIM6->DIER &= ~TIM_DIER_UIE;
    TIM6->SR = 0;
}

// Main function
int main(void)
{
    HAL_Init();
    SystemClock_Config();

    MX_GPIO_Init();
    MX_DMA_Init();
    MX_USART1_UART_Init();

    Disable_TIM6_Interrupt();

    RxQueue = xQueueCreate(10, sizeof(RxData_t));
    TxQueue = xQueueCreate(10, sizeof(TxData_t));
    txCompleteSemaphore = xSemaphoreCreateBinary();

    if (RxQueue == NULL || TxQueue == NULL || txCompleteSemaphore == NULL) {
        while (1);
    }

    // Ensure semaphore is in taken state initially
    //xSemaphoreTake(txCompleteSemaphore, 0);

    xTaskCreate(RxTask, "RxTask", 256, NULL, 1, NULL);
    xTaskCreate(TxTask, "TxTask", 256, NULL, 1, NULL);
    xTaskCreate(LedTask, "LedTask", 128, NULL, 1, NULL);

    uint8_t rxBuffer[RX_BUFFER_SIZE];
    HAL_UART_Receive_DMA(&huart1, rxBuffer, RX_BUFFER_SIZE);

    vTaskStartScheduler();

    while (1);
}

// System Clock Configuration
void SystemClock_Config(void)
{
    RCC_OscInitTypeDef RCC_OscInitStruct = {0};
    RCC_ClkInitTypeDef RCC_ClkInitStruct = {0};

    __HAL_RCC_PWR_CLK_ENABLE();
    __HAL_PWR_VOLTAGESCALING_CONFIG(PWR_REGULATOR_VOLTAGE_SCALE1);

    RCC_OscInitStruct.OscillatorType = RCC_OSCILLATORTYPE_HSE;
    RCC_OscInitStruct.HSEState = RCC_HSE_ON;
    RCC_OscInitStruct.PLL.PLLState = RCC_PLL_ON;
    RCC_OscInitStruct.PLL.PLLSource = RCC_PLLSOURCE_HSE;
    RCC_OscInitStruct.PLL.PLLM = 25;
    RCC_OscInitStruct.PLL.PLLN = 432;
    RCC_OscInitStruct.PLL.PLLP = RCC_PLLP_DIV2;
    RCC_OscInitStruct.PLL.PLLQ = 9;
    HAL_RCC_OscConfig(&RCC_OscInitStruct);

    RCC_ClkInitStruct.ClockType = RCC_CLOCKTYPE_HCLK | RCC_CLOCKTYPE_SYSCLK |
                                  RCC_CLOCKTYPE_PCLK1 | RCC_CLOCKTYPE_PCLK2;
    RCC_ClkInitStruct.SYSCLKSource = RCC_SYSCLKSOURCE_PLLCLK;
    RCC_ClkInitStruct.AHBCLKDivider = RCC_SYSCLK_DIV1;
    RCC_ClkInitStruct.APB1CLKDivider = RCC_HCLK_DIV4;
    RCC_ClkInitStruct.APB2CLKDivider = RCC_HCLK_DIV2;
    HAL_RCC_ClockConfig(&RCC_ClkInitStruct, FLASH_LATENCY_7);
}

// GPIO Initialization
void MX_GPIO_Init(void)
{
    __HAL_RCC_GPIOH_CLK_ENABLE();
    __HAL_RCC_GPIOA_CLK_ENABLE();
    __HAL_RCC_GPIOB_CLK_ENABLE();
    __HAL_RCC_GPIOI_CLK_ENABLE();

    GPIO_InitTypeDef GPIO_InitStruct = {0};
    // Configure UART1 pins (PA9: TX, PB7: RX)
    GPIO_InitStruct.Pin = GPIO_PIN_9;
    GPIO_InitStruct.Mode = GPIO_MODE_AF_PP;
    GPIO_InitStruct.Pull = GPIO_NOPULL;
    GPIO_InitStruct.Speed = GPIO_SPEED_FREQ_VERY_HIGH;
    GPIO_InitStruct.Alternate = GPIO_AF7_USART1;
    HAL_GPIO_Init(GPIOA, &GPIO_InitStruct);

    GPIO_InitStruct.Pin = GPIO_PIN_7;
    GPIO_InitStruct.Alternate = GPIO_AF7_USART1;
    HAL_GPIO_Init(GPIOB, &GPIO_InitStruct);

    // Configure green LED (PI1)
    GPIO_InitStruct.Pin = GPIO_PIN_1;
    GPIO_InitStruct.Mode = GPIO_MODE_OUTPUT_PP;
    GPIO_InitStruct.Pull = GPIO_NOPULL;
    GPIO_InitStruct.Speed = GPIO_SPEED_FREQ_LOW;
    HAL_GPIO_Init(GPIOI, &GPIO_InitStruct);

    HAL_GPIO_WritePin(GPIOI, GPIO_PIN_1, GPIO_PIN_RESET); // Initial state off
}

// DMA Initialization
void MX_DMA_Init(void)
{
    __HAL_RCC_DMA2_CLK_ENABLE();

    hdma_usart1_rx.Instance = DMA2_Stream2;
    hdma_usart1_rx.Init.Channel = DMA_CHANNEL_4;
    hdma_usart1_rx.Init.Direction = DMA_PERIPH_TO_MEMORY;
    hdma_usart1_rx.Init.PeriphInc = DMA_PINC_DISABLE;
    hdma_usart1_rx.Init.MemInc = DMA_MINC_ENABLE;
    hdma_usart1_rx.Init.PeriphDataAlignment = DMA_PDATAALIGN_BYTE;
    hdma_usart1_rx.Init.MemDataAlignment = DMA_MDATAALIGN_BYTE;
    hdma_usart1_rx.Init.Mode = DMA_NORMAL;
    hdma_usart1_rx.Init.Priority = DMA_PRIORITY_LOW;
    hdma_usart1_rx.Init.FIFOMode = DMA_FIFOMODE_DISABLE;
    HAL_DMA_Init(&hdma_usart1_rx);
    __HAL_LINKDMA(&huart1, hdmarx, hdma_usart1_rx);

    hdma_usart1_tx.Instance = DMA2_Stream7;
    hdma_usart1_tx.Init.Channel = DMA_CHANNEL_4;
    hdma_usart1_tx.Init.Direction = DMA_MEMORY_TO_PERIPH;
    hdma_usart1_tx.Init.PeriphInc = DMA_PINC_DISABLE;
    hdma_usart1_tx.Init.MemInc = DMA_MINC_ENABLE;
    hdma_usart1_tx.Init.PeriphDataAlignment = DMA_PDATAALIGN_BYTE;
    hdma_usart1_tx.Init.MemDataAlignment = DMA_MDATAALIGN_BYTE;
    hdma_usart1_tx.Init.Mode = DMA_NORMAL;
    hdma_usart1_tx.Init.Priority = DMA_PRIORITY_LOW;
    hdma_usart1_tx.Init.FIFOMode = DMA_FIFOMODE_DISABLE;
    HAL_DMA_Init(&hdma_usart1_tx);
    __HAL_LINKDMA(&huart1, hdmatx, hdma_usart1_tx);

    // Set interrupt priorities compatible with FreeRTOS
    HAL_NVIC_SetPriority(DMA2_Stream2_IRQn, 5, 0);
    HAL_NVIC_EnableIRQ(DMA2_Stream2_IRQn);
    HAL_NVIC_SetPriority(DMA2_Stream7_IRQn, 5, 0);
    HAL_NVIC_EnableIRQ(DMA2_Stream7_IRQn);
}

// USART1 Initialization
// USART1 Initialization
void MX_USART1_UART_Init(void)
{
    huart1.Instance = USART1;
    huart1.Init.BaudRate = 115200;
    huart1.Init.WordLength = UART_WORDLENGTH_8B;
    huart1.Init.StopBits = UART_STOPBITS_1;
    huart1.Init.Parity = UART_PARITY_NONE;
    huart1.Init.Mode = UART_MODE_TX_RX;
    huart1.Init.HwFlowCtl = UART_HWCONTROL_NONE;
    huart1.Init.OverSampling = UART_OVERSAMPLING_16;
    huart1.Init.OneBitSampling = UART_ONE_BIT_SAMPLE_DISABLE;
    huart1.AdvancedInit.AdvFeatureInit = UART_ADVFEATURE_NO_INIT;
    HAL_UART_Init(&huart1);

    __HAL_UART_ENABLE_IT(&huart1, UART_IT_IDLE);

    HAL_NVIC_SetPriority(USART1_IRQn, 5, 0);
    HAL_NVIC_EnableIRQ(USART1_IRQn);
}


// DMA Stream 2 IRQ Handler (RX)
void DMA2_Stream2_IRQHandler(void)
{
    HAL_DMA_IRQHandler(&hdma_usart1_rx);
}

// DMA Stream 7 IRQ Handler (TX)
void DMA2_Stream7_IRQHandler(void)
{
    HAL_DMA_IRQHandler(&hdma_usart1_tx);
}

// Error Handler
void Error_Handler(void)
{
    while (1);
}

void HAL_UART_ErrorCallback(UART_HandleTypeDef *huart)
{
    if (huart->Instance == USART1) {
        HAL_UART_Receive_DMA(&huart1, huart1.pRxBuffPtr, RX_BUFFER_SIZE);
    }
}