#include "main.h"
#include "cmsis_os.h"
#include <string.h>
#include <stdio.h>

#define LORA_FRAME_SIZE 172
#define LORA_SETTINGS_SIZE 11
#define LORA_FRAME_ID 0x01
#define LORA_SETTINGS_ID 0x02

typedef struct {
    UART_HandleTypeDef *huart;
    uint8_t *buffer;
    uint32_t rxCount;
} RxData_t;

// Task function prototypes
void UART_Task(void const *argument);
void Debug_Task(void const *argument);

// Semaphore and task definitions
osSemaphoreDef(uartSemaphore);
osSemaphoreDef(txSemaphore);
osThreadDef(UART_Task, UART_Task, osPriorityNormal, 0, 128);
osThreadDef(Debug_Task, Debug_Task, osPriorityLow, 0, 128);

UART_HandleTypeDef huart1;
DMA_HandleTypeDef hdma_usart1_rx;
DMA_HandleTypeDef hdma_usart1_tx;

uint8_t loraFrameBuffer[LORA_FRAME_SIZE];
uint8_t loraSettingsBuffer[LORA_SETTINGS_SIZE];
uint16_t rxIndex = 0;
uint8_t currentMessageType = 0x01; // 0: undetermined, 1: LoRaFrame, 2: LoRaSettings
osSemaphoreId uartSemaphore;
osSemaphoreId txSemaphore;

void SystemClock_Config(void);
static void MX_GPIO_Init(void);
static void MX_USART1_UART_Init(void);
static void MX_DMA_Init(void);

int main(void)
{
    HAL_Init();
    SystemClock_Config();
    MX_GPIO_Init();
    MX_DMA_Init();
    MX_USART1_UART_Init();

    // Create semaphores
    uartSemaphore = osSemaphoreCreate(osSemaphore(uartSemaphore), 1);
    if (uartSemaphore == NULL)
    {
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
        while (1);
    }
    txSemaphore = osSemaphoreCreate(osSemaphore(txSemaphore), 1);
    if (txSemaphore == NULL)
    {
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
        while (1);
    }

    // Create tasks
    osThreadCreate(osThread(UART_Task), NULL);
    osThreadCreate(osThread(Debug_Task), NULL);

    // Toggle debug pin to confirm initialization
    HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_5);

    // Start DMA reception (circular mode)
    if (HAL_UART_Receive_DMA(&huart1, loraFrameBuffer, LORA_FRAME_SIZE) != HAL_OK)
    {
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
        while (1);
    }

    // Toggle debug pin to confirm receive init success
    HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_3);

    // Start scheduler
    osKernelStart();

    while (1)
    {
    }
}

void HAL_UART_RxCpltCallback(UART_HandleTypeDef *huart)
{
    if (huart->Instance == USART1)
    {
        // DMA complete for LoRaFrame (circular mode handles restart)
        if (currentMessageType == 0 || currentMessageType == LORA_FRAME_ID)
        {
            if (loraFrameBuffer[0] == LORA_FRAME_ID && rxIndex == 0)
            {
                currentMessageType = LORA_FRAME_ID;
                rxIndex = LORA_FRAME_SIZE; // Full frame received
                osSemaphoreRelease(uartSemaphore);
            }
            else
            {
                // Invalid frame ID, reset and continue
                HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
                rxIndex = 0;
                currentMessageType = 0;
            }
        }
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_2);
    }
}

void HAL_UART_RxHalfCpltCallback(UART_HandleTypeDef *huart)
{
    if (huart->Instance == USART1)
    {
        // Check for LoRaSettings in the first half of the buffer
        if (currentMessageType == 0 && loraFrameBuffer[0] == LORA_SETTINGS_ID)
        {
            currentMessageType = LORA_SETTINGS_ID;
            memcpy(loraSettingsBuffer, loraFrameBuffer, LORA_SETTINGS_SIZE);
            rxIndex = LORA_SETTINGS_SIZE;
            osSemaphoreRelease(uartSemaphore);
            // Restart DMA for next message
            HAL_UART_DMAStop(&huart1);
            HAL_UART_Receive_DMA(&huart1, loraFrameBuffer, LORA_FRAME_SIZE);
        }
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_2);
    }
}

void HAL_UART_TxCpltCallback(UART_HandleTypeDef *huart)
{
    if (huart->Instance == USART1)
    {
        osSemaphoreRelease(txSemaphore);
    }
}

void HAL_UART_ErrorCallback(UART_HandleTypeDef *huart)
{
    if (huart->Instance == USART1)
    {
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
        rxIndex = 0;
        currentMessageType = 0;
        // Restart DMA reception on error
        HAL_UART_DMAStop(&huart1);
        HAL_UART_Receive_DMA(&huart1, loraFrameBuffer, LORA_FRAME_SIZE);
    }
}

void USART1_IRQHandler(void)
{
    if (__HAL_UART_GET_FLAG(&huart1, UART_FLAG_IDLE) != RESET)
    {
        __HAL_UART_CLEAR_IDLEFLAG(&huart1);
        // Handle idle line detection
        uint32_t dma_remaining = __HAL_DMA_GET_COUNTER(&hdma_usart1_rx);
        uint32_t bytes_received = LORA_FRAME_SIZE - dma_remaining;

        if (bytes_received >= 1)
        {
            if (loraFrameBuffer[0] == LORA_FRAME_ID && bytes_received >= LORA_FRAME_SIZE)
            {
                currentMessageType = LORA_FRAME_ID;
                rxIndex = LORA_FRAME_SIZE;
                osSemaphoreRelease(uartSemaphore);
            }
            else if (loraFrameBuffer[0] == LORA_SETTINGS_ID && bytes_received >= LORA_SETTINGS_SIZE)
            {
                currentMessageType = LORA_SETTINGS_ID;
                memcpy(loraSettingsBuffer, loraFrameBuffer, LORA_SETTINGS_SIZE);
                rxIndex = LORA_SETTINGS_SIZE;
                osSemaphoreRelease(uartSemaphore);
                // Restart DMA for next message
                HAL_UART_DMAStop(&huart1);
                HAL_UART_Receive_DMA(&huart1, loraFrameBuffer, LORA_FRAME_SIZE);
            }
            else
            {
                // Invalid or incomplete message
                HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
                rxIndex = 0;
                currentMessageType = 0;
                HAL_UART_DMAStop(&huart1);
                HAL_UART_Receive_DMA(&huart1, loraFrameBuffer, LORA_FRAME_SIZE);
            }
            HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_3);
        }
    }
    HAL_UART_IRQHandler(&huart1);
}

void DMA2_Stream2_IRQHandler(void)
{
    HAL_DMA_IRQHandler(&hdma_usart1_rx);
}

void DMA2_Stream7_IRQHandler(void)
{
    HAL_DMA_IRQHandler(&hdma_usart1_tx);
}

void UART_Task(void const *argument)
{
    (void)argument;
    for (;;)
    {
        if (osSemaphoreWait(uartSemaphore, osWaitForever) == osOK)
        {
            // Process received message
            if (currentMessageType == LORA_FRAME_ID && rxIndex == LORA_FRAME_SIZE)
            {
                // Single toggle for LoRaFrame
                HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_1);
                HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
                
                // Transmit LoRaFrame via DMA
                if (HAL_UART_Transmit_DMA(&huart1, loraFrameBuffer, LORA_FRAME_SIZE) == HAL_OK)
                {
                    osSemaphoreWait(txSemaphore, osWaitForever);
                }
                else
                {
                    HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
                }
            }
            else if (currentMessageType == LORA_SETTINGS_ID && rxIndex == LORA_SETTINGS_SIZE)
            {
                // Double toggle for LoRaSettings
                HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_1);
                HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
                HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
                
                // Transmit LoRaSettings via DMA
                if (HAL_UART_Transmit_DMA(&huart1, loraSettingsBuffer, LORA_SETTINGS_SIZE) == HAL_OK)
                {
                    osSemaphoreWait(txSemaphore, osWaitForever);
                }
                else
                {
                    HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
                }
            }
            else
            {
                // Triple toggle for invalid or incomplete message
                HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
                HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
                HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
            }

            // Reset for next message
            rxIndex = 0;
            currentMessageType = 0;
        }
    }
}

void Debug_Task(void const *argument)
{
    (void)argument;
    for (;;)
    {
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_1);
        osDelay(100);
    }
}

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

    if (HAL_RCC_OscConfig(&RCC_OscInitStruct) != HAL_OK)
    {
        while (1);
    }

    RCC_ClkInitStruct.ClockType = RCC_CLOCKTYPE_HCLK
                                | RCC_CLOCKTYPE_SYSCLK
                                | RCC_CLOCKTYPE_PCLK1
                                | RCC_CLOCKTYPE_PCLK2;
    RCC_ClkInitStruct.SYSCLKSource = RCC_SYSCLKSOURCE_PLLCLK;
    RCC_ClkInitStruct.AHBCLKDivider = RCC_SYSCLK_DIV1;
    RCC_ClkInitStruct.APB1CLKDivider = RCC_HCLK_DIV4;
    RCC_ClkInitStruct.APB2CLKDivider = RCC_HCLK_DIV2;

    if (HAL_RCC_ClockConfig(&RCC_ClkInitStruct, FLASH_LATENCY_7) != HAL_OK)
    {
        while (1);
    }
}

static void MX_GPIO_Init(void)
{
    __HAL_RCC_GPIOI_CLK_ENABLE();

    GPIO_InitTypeDef GPIO_InitStruct = {0};
    GPIO_InitStruct.Pin = GPIO_PIN_1;
    GPIO_InitStruct.Mode = GPIO_MODE_OUTPUT_PP;
    GPIO_InitStruct.Pull = GPIO_NOPULL;
    GPIO_InitStruct.Speed = GPIO_SPEED_FREQ_LOW;
    HAL_GPIO_Init(GPIOI, &GPIO_InitStruct);

    GPIO_InitStruct.Pin = GPIO_PIN_2 | GPIO_PIN_3 | GPIO_PIN_4 | GPIO_PIN_5;
    HAL_GPIO_Init(GPIOI, &GPIO_InitStruct);
}

static void MX_DMA_Init(void)
{
    __HAL_RCC_DMA2_CLK_ENABLE();

    // DMA for UART RX
    hdma_usart1_rx.Instance = DMA2_Stream2;
    hdma_usart1_rx.Init.Channel = DMA_CHANNEL_4;
    hdma_usart1_rx.Init.Direction = DMA_PERIPH_TO_MEMORY;
    hdma_usart1_rx.Init.PeriphInc = DMA_PINC_DISABLE;
    hdma_usart1_rx.Init.MemInc = DMA_MINC_ENABLE;
    hdma_usart1_rx.Init.PeriphDataAlignment = DMA_PDATAALIGN_BYTE;
    hdma_usart1_rx.Init.MemDataAlignment = DMA_MDATAALIGN_BYTE;
    hdma_usart1_rx.Init.Mode = DMA_CIRCULAR;
    hdma_usart1_rx.Init.Priority = DMA_PRIORITY_HIGH;
    hdma_usart1_rx.Init.FIFOMode = DMA_FIFOMODE_DISABLE;
    if (HAL_DMA_Init(&hdma_usart1_rx) != HAL_OK)
    {
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
        while (1);
    }

    __HAL_LINKDMA(&huart1, hdmarx, hdma_usart1_rx);

    // DMA for UART TX
    hdma_usart1_tx.Instance = DMA2_Stream7;
    hdma_usart1_tx.Init.Channel = DMA_CHANNEL_4;
    hdma_usart1_tx.Init.Direction = DMA_MEMORY_TO_PERIPH;
    hdma_usart1_tx.Init.PeriphInc = DMA_PINC_DISABLE;
    hdma_usart1_tx.Init.MemInc = DMA_MINC_ENABLE;
    hdma_usart1_tx.Init.PeriphDataAlignment = DMA_PDATAALIGN_BYTE;
    hdma_usart1_tx.Init.MemDataAlignment = DMA_MDATAALIGN_BYTE;
    hdma_usart1_tx.Init.Mode = DMA_NORMAL;
    hdma_usart1_tx.Init.Priority = DMA_PRIORITY_HIGH;
    hdma_usart1_tx.Init.FIFOMode = DMA_FIFOMODE_DISABLE;
    if (HAL_DMA_Init(&hdma_usart1_tx) != HAL_OK)
    {
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
        while (1);
    }

    __HAL_LINKDMA(&huart1, hdmatx, hdma_usart1_tx);

    // Enable DMA interrupts
    HAL_NVIC_SetPriority(DMA2_Stream2_IRQn, 7, 0);
    HAL_NVIC_EnableIRQ(DMA2_Stream2_IRQn);
    HAL_NVIC_SetPriority(DMA2_Stream7_IRQn, 7, 0);
    HAL_NVIC_EnableIRQ(DMA2_Stream7_IRQn);
}

static void MX_USART1_UART_Init(void)
{
    __HAL_RCC_USART1_CLK_ENABLE();
    __HAL_RCC_GPIOA_CLK_ENABLE();
    __HAL_RCC_GPIOB_CLK_ENABLE();

    GPIO_InitTypeDef GPIO_InitStruct = {0};

    GPIO_InitStruct.Pin = GPIO_PIN_9;
    GPIO_InitStruct.Mode = GPIO_MODE_AF_PP;
    GPIO_InitStruct.Pull = GPIO_NOPULL;
    GPIO_InitStruct.Speed = GPIO_SPEED_FREQ_VERY_HIGH;
    GPIO_InitStruct.Alternate = GPIO_AF7_USART1;
    HAL_GPIO_Init(GPIOA, &GPIO_InitStruct);

    GPIO_InitStruct.Pin = GPIO_PIN_7;
    GPIO_InitStruct.Alternate = GPIO_AF7_USART1;
    HAL_GPIO_Init(GPIOB, &GPIO_InitStruct);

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

    if (HAL_UART_Init(&huart1) != HAL_OK)
    {
        HAL_GPIO_TogglePin(GPIOI, GPIO_PIN_4);
        while (1);
    }

    __HAL_UART_ENABLE_IT(&huart1, UART_IT_IDLE);

    HAL_NVIC_SetPriority(USART1_IRQn, 8, 0);
    HAL_NVIC_EnableIRQ(USART1_IRQn);
}