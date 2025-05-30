#ifndef QUEUES_H
#define QUEUES_H

#include "queue.h"
#include "usart.h" 
#include "DataFrame.h"
#include "semphr.h"


#define MAX_TX_SIZE 256

extern QueueHandle_t RxQueue;
extern QueueHandle_t SendQueue;



#endif // QUEUES_H
