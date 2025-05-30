#include "FreeRTOS.h"
#include "task.h"
#include "semphr.h"
#include "i2c.h"
#include "DataFrame.h"
static SemaphoreHandle_t i2c_data_ready_semaphore2 = NULL;

extern UtilityData_t UtilityData;