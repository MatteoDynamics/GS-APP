#pragma once

#define LOGE(fmt, ...)  printf("\033[0;31m[ERROR] " fmt "\033[0m\r\n", ##__VA_ARGS__)  // red
#define LOGI(fmt, ...)  printf("\033[0;32m[INFO ] " fmt "\033[0m\r\n", ##__VA_ARGS__)  // green


