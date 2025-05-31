/* USER CODE BEGIN Header */
/**
 ******************************************************************************
 * File Name          : app_freertos.c
 * Description        : Code for freertos applications
 ******************************************************************************
 * @attention
 *
 * Copyright (c) 2025 STMicroelectronics.
 * All rights reserved.
 *
 * This software is licensed under terms that can be found in the LICENSE file
 * in the root directory of this software component.
 * If no LICENSE file comes with this software, it is provided AS-IS.
 *
 ******************************************************************************
 */
/* USER CODE END Header */

/* Includes ------------------------------------------------------------------*/
#include "FreeRTOS.h"
#include "task.h"
#include "main.h"
#include "cmsis_os.h"

/* Private includes ----------------------------------------------------------*/
/* USER CODE BEGIN Includes */
#include "Logs.h"
#include "Lora.h"
#include "DataFrame.h"
#include "Queues.h"
#include "usart.h"
#include <string.h>
#include "i2c.h"
#include "semphr.h"
#include "i2c_slave.h"
#define MAX_CHUNK_SIZE 128        // Size of each chunk (adjust based on memory)
#define MAX_AT_RESPONSE_SIZE 1024 // Max expected response size (1 KB)
#define SWITCH_WAIT_TIMEOUT_MS  5000
#define SWITCH_POLL_INTERVAL_MS 100

#define IS_SWITCH_ON(status, idx) ((status) & (1 << (idx)))
#define IS_LED_ON(status, index) ((status) & (1 << (index)))

/* USER CODE END Includes */

/* Private typedef -----------------------------------------------------------*/
/* USER CODE BEGIN PTD */
typedef struct
{
  char data[MAX_CHUNK_SIZE]; // Buffer for a chunk of data
  uint8_t length;            // Length of data in this chunk
  uint8_t is_complete;       // Flag to indicate complete message
} LoraQueueMsg_t;
/* USER CODE END PTD */

/* Private define ------------------------------------------------------------*/
/* USER CODE BEGIN PD */
// #define TAG 111
#define QUEUE_SIZE 10

/* USER CODE END PD */

/* Private macro -------------------------------------------------------------*/
/* USER CODE BEGIN PM */

/* USER CODE END PM */

/* Private variables ---------------------------------------------------------*/
/* USER CODE BEGIN Variables */
QueueHandle_t RxQueue;
QueueHandle_t SendQueue;
osThreadId_t rxTaskHandle;
osThreadId_t txTaskHandle;
static uint8_t i2c_rx_buffer[I2C_BUFFER_SIZE];
static uint8_t i2c_tx_buffer[I2C_BUFFER_SIZE];
SemaphoreHandle_t txCompleteSemaphore = NULL;

const osThreadAttr_t rxTask_attributes = {
    .name = "rxTask",
    .priority = (osPriority_t)osPriorityHigh,
    .stack_size = 128 * 10};

const osThreadAttr_t txTask_attributes = {
    .name = "TxTask",
    .priority = (osPriority_t)osPriorityHigh,
    .stack_size = 128 * 10};

/* USER CODE END Variables */
/* Definitions for defaultTask */
osThreadId_t defaultTaskHandle;
const osThreadAttr_t defaultTask_attributes = {
    .name = "defaultTask",
    .priority = (osPriority_t)osPriorityNormal,
    .stack_size = 128 * 4};

/* Private function prototypes -----------------------------------------------*/
/* USER CODE BEGIN FunctionPrototypes */
osThreadId_t InitTaskHandle;
const osThreadAttr_t InitTask_attributes = {
    .name = "InitTask",
    .priority = (osPriority_t)osPriorityNormal,
    .stack_size = 128 * 4};

void SendTask(void const *argument);
void RxTask(void const *argument);
/* USER CODE END FunctionPrototypes */

void StartDefaultTask(void *argument);

void MX_FREERTOS_Init(void); /* (MISRA C 2004 rule 8.1) */

/**
 * @brief  FreeRTOS initialization
 * @param  None
 * @retval None
 */
void MX_FREERTOS_Init(void)
{
  /* USER CODE BEGIN Init */

  /* USER CODE END Init */

  /* USER CODE BEGIN RTOS_MUTEX */
  /* add mutexes, ... */
  /* USER CODE END RTOS_MUTEX */

  /* USER CODE BEGIN RTOS_SEMAPHORES */
  /* add semaphores, ... */
  /* USER CODE END RTOS_SEMAPHORES */

  /* USER CODE BEGIN RTOS_TIMERS */
  /* start timers, add new ones, ... */
  /* USER CODE END RTOS_TIMERS */

  /* USER CODE BEGIN RTOS_QUEUES */
  /* add queues, ... */

  RxQueue = xQueueCreate(10, sizeof(RxData_t));
  SendQueue = xQueueCreate(10, sizeof(TxData_t));
  if (RxQueue == NULL || SendQueue == NULL)
  {
    while (1)
      ; // Error
  }
  /* USER CODE END RTOS_QUEUES */

  /* Create the thread(s) */
  /* creation of defaultTask */
  defaultTaskHandle = osThreadNew(StartDefaultTask, NULL, &defaultTask_attributes);

  /* USER CODE BEGIN RTOS_THREADS */
  /* add threads, ... */

  /* USER CODE END RTOS_THREADS */

  /* USER CODE BEGIN RTOS_EVENTS */
  /* add events, ... */
  /* USER CODE END RTOS_EVENTS */
}

/* USER CODE BEGIN Header_StartDefaultTask */
/**
 * @brief  Function implementing the defaultTask thread.
 * @param  argument: Not used
 * @retval None
 */
/* USER CODE END Header_StartDefaultTask */
void StartDefaultTask(void *argument)
{
  /* USER CODE BEGIN StartDefaultTask */
  /* Infinite loop */
  for (;;)
  {
    osDelay(1);
  }
  /* USER CODE END StartDefaultTask */
}

/* Private application code --------------------------------------------------*/
/* USER CODE BEGIN Application */
void InitTask(void *argument)
{
  osStatus_t status;
  /* Infinite loop */
  for (;;)
  {

    // LoraInit(&lora);

    Start_I2C_Slave_Task();
    status = osThreadTerminate(InitTaskHandle);
    osDelay(1);
  }

  if (status == osOK)
  {
    LOGI("TASK APP_INIT TERMINATED");
  }
  else
  {
    LOGE("ERROR TASK APP_INIT NOT TERMINATED ");
  }
}

void RxTask(void const *argument)
{
  RxData_t rxData;
  TxData_t txData;
  uint8_t tempBuffer[BUFFER_SIZE];

  while (1)
  {
    xQueueReceive(RxQueue, &rxData, portMAX_DELAY);
    if (rxData.rxCount <= BUFFER_SIZE)
    {
      memcpy(tempBuffer, rxData.buffer, rxData.rxCount);
      if (rxData.rxCount <= MAX_TX_SIZE)
      {
        txData.huart = (rxData.huart == &huart2) ? &huart1 : &huart2;
        memcpy(txData.data, tempBuffer, rxData.rxCount);
        txData.length = rxData.rxCount;
        xQueueSend(SendQueue, &txData, portMAX_DELAY);
      }
    }
  }
}

void SendTask(void const *argument)
{
  TxData_t txData;
  char response[RX_BUFFER_SIZE];

  while (1)
  {
    if (xQueueReceive(SendQueue, &txData, portMAX_DELAY) == pdPASS)
    {
      if (txData.huart == &huart1)
      {                                    // Lora UART
        txData.data[txData.length] = '\0'; // Null-terminate
        uint8_t cmd = txData.data[0];
        uint8_t switch_led_Mask[2] = {0};

        switch (cmd)
        {
        case CMD_IGNITER:
          switch_led_Mask[0] = SW_0;          // Switch mask
          switch_led_Mask[1] = LED_0 | LED_1; // 2x igniter LEDs
          break;

        case CMD_DISCONNECT_1:
          switch_led_Mask[0] = SW_1;          // Switch mask
          switch_led_Mask[1] = LED_2 | LED_3; // 2x droid LEDs
          break;

        case CMD_DISCONNECT_2:
          switch_led_Mask[0] = SW_2;
          switch_led_Mask[1] = LED_2 | LED_3;
          break;

        case CMD_DEPR_N2:
          switch_led_Mask[0] = SW_3;
          break;

        case CMD_DEPR_N20:
          switch_led_Mask[0] = SW_4;
          break;

        case CMD_FILL_N2:
          switch_led_Mask[0] = SW_5;
          break;

        case CMD_FILL_N20:
          switch_led_Mask[0] = SW_6;
          break;

        case CMD_MICHAL_GRZYB:
          switch_led_Mask[0] = SW_7;
          break;
        case 0x01: // SETTINGS frame
          // Lora_SendSettings((char *)txData.data, response, RESPONSE_TIMEOUT_MS);
          // printf("Settings frame: %s\n", (char *)txData.data);
          switch_led_Mask[0] = 0;
          switch_led_Mask[1] = 0;
        default:
          switch_led_Mask[0] = 0;
          switch_led_Mask[1] = 0;
          break;
        }

        if (switch_led_Mask[0] != 0)
        {
          uint32_t startTime = HAL_GetTick();
          // Wait for switch press with timeout
          while ((HAL_GetTick() - startTime) < SWITCH_WAIT_TIMEOUT_MS)
          { // 5 sekund na klikniecie przycisku
            if (IS_SWITCH_ON(UtilityData.sw_leds_status[0], switch_led_Mask[0]))
            {
              Lora_SendCommand((char *)txData.data, response, RESPONSE_TIMEOUT_MS);
              break;
            }
            vTaskDelay(pdMS_TO_TICKS(SWITCH_POLL_INTERVAL_MS));
          }
          // Could add else timeout handling here if needed
        }
        else
        {
          // No switch required, send immediately
          Lora_SendCommand((char *)txData.data, response, RESPONSE_TIMEOUT_MS);
        }
      }
      else
      {
        // Normal DMA transmit for other UARTs
        HAL_UART_Transmit_DMA(txData.huart, txData.data, txData.length);
        xSemaphoreTake(txCompleteSemaphore, portMAX_DELAY);
      }
    }
  }
}

void HAL_UART_TxCpltCallback(UART_HandleTypeDef *huart)
{
  BaseType_t xHigherPriorityTaskWoken = pdFALSE;

  // Optional: distinguish between UARTs
  if (huart == &huart1 || huart == &huart2)
  {
    xSemaphoreGiveFromISR(txCompleteSemaphore, &xHigherPriorityTaskWoken);
  }

  portYIELD_FROM_ISR(xHigherPriorityTaskWoken); // Force context switch if needed
}
