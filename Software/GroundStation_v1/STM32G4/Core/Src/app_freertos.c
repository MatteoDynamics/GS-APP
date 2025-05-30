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
#define MAX_CHUNK_SIZE 128 // Size of each chunk (adjust based on memory)
#define MAX_AT_RESPONSE_SIZE 1024 // Max expected response size (1 KB)
/* USER CODE END Includes */

/* Private typedef -----------------------------------------------------------*/
/* USER CODE BEGIN PTD */
typedef struct {
    char data[MAX_CHUNK_SIZE]; // Buffer for a chunk of data
    uint8_t length;           // Length of data in this chunk
    uint8_t is_complete;      // Flag to indicate complete message
} LoraQueueMsg_t;
/* USER CODE END PTD */

/* Private define ------------------------------------------------------------*/
/* USER CODE BEGIN PD */
//#define TAG 111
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



const osThreadAttr_t rxTask_attributes = {
  .name = "rxTask",
  .priority = (osPriority_t) osPriorityHigh,
  .stack_size = 128 * 10
};

const osThreadAttr_t txTask_attributes = {
  .name = "TxTask",
  .priority = (osPriority_t) osPriorityHigh,
  .stack_size = 128 * 10
};




/* USER CODE END Variables */
/* Definitions for defaultTask */
osThreadId_t defaultTaskHandle;
const osThreadAttr_t defaultTask_attributes = {
  .name = "defaultTask",
  .priority = (osPriority_t) osPriorityNormal,
  .stack_size = 128 * 4
};

/* Private function prototypes -----------------------------------------------*/
/* USER CODE BEGIN FunctionPrototypes */
osThreadId_t InitTaskHandle;
const osThreadAttr_t InitTask_attributes = {
  .name = "InitTask",
  .priority = (osPriority_t) osPriorityNormal,
  .stack_size = 128 * 4
};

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
void MX_FREERTOS_Init(void) {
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
    if (RxQueue == NULL || SendQueue == NULL) {
        while (1); // Error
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
  for(;;)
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
  for(;;)
  {

  //LoraInit(&lora);


  Start_I2C_Slave_Task();
  status  = osThreadTerminate(InitTaskHandle);
  osDelay(1);
  }

  if (status == osOK) {
    LOGI("TASK APP_INIT TERMINATED");

  }
  else {
    LOGE("ERROR TASK APP_INIT NOT TERMINATED ");
  }
  
}

void RxTask(void const *argument) {
    RxData_t rxData;
    TxData_t txData;
    uint8_t tempBuffer[BUFFER_SIZE];

    while (1) {
        xQueueReceive(RxQueue, &rxData, portMAX_DELAY);
        if (rxData.rxCount <= BUFFER_SIZE) {
            memcpy(tempBuffer, rxData.buffer, rxData.rxCount);
            if (rxData.rxCount <= MAX_TX_SIZE) {
                txData.huart = (rxData.huart == &huart2) ? &huart1 : &huart2;
                memcpy(txData.data, tempBuffer, rxData.rxCount);
                txData.length = rxData.rxCount;
                xQueueSend(SendQueue, &txData, portMAX_DELAY);
            }
        }
    }
}

void SendTask(void const *argument) {
    TxData_t txData;
    while (1) {
        xQueueReceive(SendQueue, &txData, portMAX_DELAY);
        HAL_UART_Transmit_DMA(txData.huart, txData.data, txData.length);
        while (HAL_UART_GetState(txData.huart) == HAL_UART_STATE_BUSY_TX) {
            taskYIELD();
        }
    }
}






