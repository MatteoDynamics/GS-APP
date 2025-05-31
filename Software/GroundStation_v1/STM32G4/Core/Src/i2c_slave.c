#include "../Inc/i2c_slave.h"

static SemaphoreHandle_t i2c_data_ready_semaphore = NULL;

UtilityData_t UtilityData;
void I2C_Slave_Task(void *pvParameters) {
    // Initialize I2C slave receive in interrupt mode
    HAL_I2C_Slave_Receive_IT(&hi2c1, i2c_rx_buffer, I2C_BUFFER_SIZE);

    while (1) {
        // Wait for I2C data (semaphore given in I2C callback)
        if (xSemaphoreTake(i2c_data_ready_semaphore, portMAX_DELAY) == pdTRUE) {
            // Copy the 2 bytes from i2c_rx_buffer to sw_leds_status
            memcpy(UtilityData.sw_leds_status, i2c_rx_buffer, I2C_BUFFER_SIZE);

            // Re-enable I2C slave receive for the next message
            HAL_I2C_Slave_Receive_IT(&hi2c1, i2c_rx_buffer, I2C_BUFFER_SIZE);
        }
    }
}

void HAL_I2C_SlaveRxCpltCallback(I2C_HandleTypeDef *hi2c) {
    // Signal the task that data is ready
    BaseType_t xHigherPriorityTaskWoken = pdFALSE;
    xSemaphoreGiveFromISR(i2c_data_ready_semaphore, &xHigherPriorityTaskWoken);
    portYIELD_FROM_ISR(xHigherPriorityTaskWoken);
}

// I2C Error Callback
void HAL_I2C_ErrorCallback(I2C_HandleTypeDef *hi2c) {
    //printf("I2C Error\n");
    // Re-enable I2C slave receive
    //HAL_I2C_Slave_Receive_IT(&hi2c1, i2c_rx_buffer, I2C_BUFFER_SIZE);
}
/* USER CODE END Application */
void Start_I2C_Slave_Task(void) {
    // Create semaphore
    i2c_data_ready_semaphore = xSemaphoreCreateBinary();
    if (i2c_data_ready_semaphore == NULL) {
        printf("Semaphore Creation Failed\n");
        return;
    }

    // Create I2C slave task
    xTaskCreate(
        I2C_Slave_Task,
        "I2C_Slave_Task",
        configMINIMAL_STACK_SIZE,
        NULL,
        tskIDLE_PRIORITY + 1,
        NULL
    );
}