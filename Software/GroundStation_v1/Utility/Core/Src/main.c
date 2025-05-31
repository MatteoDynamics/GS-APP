/* USER CODE BEGIN Header */
/**
  ******************************************************************************
  * @file           : main.c
  * @brief          : Main program body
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
#include "main.h"
#include "i2c.h"
#include "usart.h"
#include "gpio.h"

/* Private includes ----------------------------------------------------------*/
/* USER CODE BEGIN Includes */
#include <stdio.h>
/* USER CODE END Includes */

/* Private typedef -----------------------------------------------------------*/
/* USER CODE BEGIN PTD */

/* USER CODE END PTD */

/* Private define ------------------------------------------------------------*/
/* USER CODE BEGIN PD */
#define LED_SW_SIZE   2
#define SLAVE_ADDR    0x32 // Shift applied in function
#define EXPANDER_ADDR 0x43 // Shift applied in function
//TODO: TO ADD NEW SWITCH AND LED JUST ADD SW(i) in Switch_t enum, then add LED in LED_t enum
//TODO: THEN ADD NEW member in SWITCHLEDMAPPING STRUCT ev erything accordingly to schematics
typedef enum {
    SW_1 = (1 << 0),
    SW_2 = (1 << 1),
    SW_3 = (1 << 2),
    SW_4 = (1 << 3),
    SW_5 = (1 << 4),
    SW_6 = (1 << 5),
    SW_7 = (1 << 6),
    SW_8 = (1 << 7),
    SW_NUMBERS   // Automatically 8
} Switch_t;

typedef enum {
    LED_1 = (1 << 2), // Bit 2
    LED_2 = (1 << 1), // Bit 1
    LED_3 = (1 << 0), // Bit 0
    LED_4 = (1 << 3), // Bit 3
    LED_NUMBERS   // Automatically 4
} Led_t;

// Struct to combine switch and LED information
typedef struct {
    uint16_t pin;       // GPIO pin for the switch
    uint8_t sw_bit;     // Switch bit in sw_leds_status
    Led_t led_bit;      // LED bit (LED_NONE if no LED)
} SwitchLedMapping_t;

// Define LED_NONE for switches without LEDs
#define LED_NONE 0

// Mapping array with switch pins, switch bits, and LED bits
static const SwitchLedMapping_t switch_led_map[] = {
    {GPIO_PIN_8,  SW_1, LED_1}, // SW1 -> LED1
    {GPIO_PIN_9,  SW_2, LED_2}, // SW2 -> LED2
    {GPIO_PIN_10, SW_3, LED_3}, // SW3 -> LED3
    {GPIO_PIN_11, SW_4, LED_4}, // SW4 -> LED4
    {GPIO_PIN_5,  SW_5, LED_NONE}, // SW5 -> No LED
    {GPIO_PIN_6,  SW_6, LED_NONE}, // SW6 -> No LED
    {GPIO_PIN_4,  SW_7, LED_NONE}, // SW7 -> No LED
    {GPIO_PIN_7,  SW_8, LED_NONE}  // SW8 -> No LED
};

/* USER CODE END PD */

/* Private macro -------------------------------------------------------------*/
/* USER CODE BEGIN PM */

/* USER CODE END PM */

/* Private variables ---------------------------------------------------------*/

/* USER CODE BEGIN PV */
static volatile uint8_t sw_leds_status[LED_SW_SIZE] = {0};
static uint8_t LEDS_STATE = 0;
static volatile uint8_t is_handling_interrupt = 0; // Reentrancy guard
static uint8_t last_sw_state = 0; // Track previous switch states
static uint8_t last_led_state = 0; // Track previous LED states

int __io_putchar(int ch)
{
  if (ch == '\n') {
    __io_putchar('\r');
  }

  HAL_UART_Transmit(&huart2, (uint8_t*)&ch, 1, HAL_MAX_DELAY);

  return 1;
}
/* USER CODE END PV */

/* Private function prototypes -----------------------------------------------*/
void SystemClock_Config(void);
/* USER CODE BEGIN PFP */

/* USER CODE END PFP */

/* Private user code ---------------------------------------------------------*/
/* USER CODE BEGIN 0 */

void init_expander(I2C_HandleTypeDef *i2c_handle)
{
    uint8_t GPIO_OUTPUT = 0xFF; // All pins as outputs
    if (HAL_I2C_Mem_Write(i2c_handle, EXPANDER_ADDR << 1, 0x03, 1, &GPIO_OUTPUT, 1, 100) != HAL_OK)
    {
        printf("I2C SIE ZESRAŁO\n");
    }
}

void led_on(Led_t led)
{
    if (led != LED_NONE) {
        LEDS_STATE |= led;
    }
}

void led_off(Led_t led)
{
    if (led != LED_NONE) {
        LEDS_STATE &= ~led;
    }
}

void update_expander(I2C_HandleTypeDef *i2c_handle)
{
    if (LEDS_STATE != last_led_state) {
        if (HAL_I2C_Mem_Write(i2c_handle, EXPANDER_ADDR << 1, 0x05, 1, &LEDS_STATE, 1, 100) != HAL_OK)
        {
            printf("LED UPDATE FAIL SET I2C\n");
        }
        last_led_state = LEDS_STATE;
    }
}

void i2c_send_sw_leds_state(I2C_HandleTypeDef *i2c_handle)
{
    if (HAL_I2C_Master_Transmit(i2c_handle, SLAVE_ADDR << 1, (uint8_t *)sw_leds_status, sizeof(sw_leds_status),100) != HAL_OK)
    {
        printf("I2C SIE ZESRAŁO\n");
    }
}

void check_sw_states()
{
    uint8_t new_sw_state = 0; // Temporary state for switches
    for (int i = 0; i < SW_NUMBERS; ++i)
    {
        if (HAL_GPIO_ReadPin(GPIOA, switch_led_map[i].pin) == GPIO_PIN_SET)
        {
            new_sw_state |= switch_led_map[i].sw_bit;
            // Check if switch state changed from off to on
            if (!(last_sw_state & switch_led_map[i].sw_bit))
            {
                led_on(switch_led_map[i].led_bit);
            }
        }
        else
        {
            // Check if switch state changed from on to off
            if (last_sw_state & switch_led_map[i].sw_bit)
            {
                led_off(switch_led_map[i].led_bit);
            }
        }
    }

    // Update switch state
    sw_leds_status[0] = new_sw_state;
    last_sw_state = new_sw_state;

    // Update I2C expander only if LED states changed
    update_expander(&hi2c1);
}

void init_sw_leds(void)
{
    init_expander(&hi2c1);
    sw_leds_status[0] = 0;
    LEDS_STATE = 0;
    last_sw_state = 0;
    last_led_state = 0;
    check_sw_states();
}

void HAL_GPIO_EXTI_Callback(uint16_t GPIO_Pin)
{
    (void)GPIO_Pin; // Silence缓

    if (is_handling_interrupt)
    {
        return;
    }
    is_handling_interrupt = 1;

    check_sw_states();
    i2c_send_sw_leds_state(&hi2c1);

    is_handling_interrupt = 0;
}

/* USER CODE END 0 */

/**
  * @brief  The application entry point.
  * @retval int
  */
int main(void)
{

  /* USER CODE BEGIN 1 */

  /* USER CODE END 1 */

  /* MCU Configuration--------------------------------------------------------*/

  /* Reset of all peripherals, Initializes the Flash interface and the Systick. */
  HAL_Init();

  /* USER CODE BEGIN Init */

  /* USER CODE END Init */

  /* Configure the system clock */
  SystemClock_Config();

  /* USER CODE BEGIN SysInit */

  /* USER CODE END SysInit */

  /* Initialize all configured peripherals */
  MX_GPIO_Init();
  MX_I2C1_Init();
  MX_USART2_UART_Init();
  /* USER CODE BEGIN 2 */
  init_sw_leds();
  /* USER CODE END 2 */

  /* Infinite loop */
  /* USER CODE BEGIN WHILE */
  while (1)
  {
    /* USER CODE END WHILE */

    /* USER CODE BEGIN 3 */
  }
  /* USER CODE END 3 */
}

/**
  * @brief System Clock Configuration
  * @retval None
  */
void SystemClock_Config(void)
{
  RCC_OscInitTypeDef RCC_OscInitStruct = {0};
  RCC_ClkInitTypeDef RCC_ClkInitStruct = {0};

  /** Configure the main internal regulator output voltage
  */
  HAL_PWREx_ControlVoltageScaling(PWR_REGULATOR_VOLTAGE_SCALE1_BOOST);

  /** Initializes the RCC Oscillators according to the specified parameters
  * in the RCC_OscInitTypeDef structure.
  */
  RCC_OscInitStruct.OscillatorType = RCC_OSCILLATORTYPE_HSI;
  RCC_OscInitStruct.HSIState = RCC_HSI_ON;
  RCC_OscInitStruct.HSICalibrationValue = RCC_HSICALIBRATION_DEFAULT;
  RCC_OscInitStruct.PLL.PLLState = RCC_PLL_ON;
  RCC_OscInitStruct.PLL.PLLSource = RCC_PLLSOURCE_HSI;
  RCC_OscInitStruct.PLL.PLLM = RCC_PLLM_DIV4;
  RCC_OscInitStruct.PLL.PLLN = 85;
  RCC_OscInitStruct.PLL.PLLP = RCC_PLLP_DIV2;
  RCC_OscInitStruct.PLL.PLLQ = RCC_PLLQ_DIV2;
  RCC_OscInitStruct.PLL.PLLR = RCC_PLLR_DIV2;
  if (HAL_RCC_OscConfig(&RCC_OscInitStruct) != HAL_OK)
  {
    Error_Handler();
  }

  /** Initializes the CPU, AHB and APB buses clocks
  */
  RCC_ClkInitStruct.ClockType = RCC_CLOCKTYPE_HCLK|RCC_CLOCKTYPE_SYSCLK
                              |RCC_CLOCKTYPE_PCLK1|RCC_CLOCKTYPE_PCLK2;
  RCC_ClkInitStruct.SYSCLKSource = RCC_SYSCLKSOURCE_PLLCLK;
  RCC_ClkInitStruct.AHBCLKDivider = RCC_SYSCLK_DIV1;
  RCC_ClkInitStruct.APB1CLKDivider = RCC_HCLK_DIV1;
  RCC_ClkInitStruct.APB2CLKDivider = RCC_HCLK_DIV1;

  if (HAL_RCC_ClockConfig(&RCC_ClkInitStruct, FLASH_LATENCY_4) != HAL_OK)
  {
    Error_Handler();
  }
}

/* USER CODE BEGIN 4 */

/* USER CODE END 4 */

/**
  * @brief  This function is executed in case of error occurrence.
  * @retval None
  */
void Error_Handler(void)
{
  /* USER CODE BEGIN Error_Handler_Debug */
  /* User can add his own implementation to report the HAL error return state */
  __disable_irq();
  while (1)
  {
  }
  /* USER CODE END Error_Handler_Debug */
}

#ifdef  USE_FULL_ASSERT
/**
  * @brief  Reports the name of the source file and the source line number
  *         where the assert_param error has occurred.
  * @param  file: pointer to the source file name
  * @param  line: assert_param error line source number
  * @retval None
  */
void assert_failed(uint8_t *file, uint32_t line)
{
  /* USER CODE BEGIN 6 */
  /* User can add his own implementation to report the file name and line number,
     ex: printf("Wrong parameters value: file %s on line %d\r\n", file, line) */
  /* USER CODE END 6 */
}
#endif /* USE_FULL_ASSERT */
