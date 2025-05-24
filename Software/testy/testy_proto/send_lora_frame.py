import serial
import lora_frame_pb2
import time
from google.protobuf.message import EncodeError

# Message IDs
LORA_FRAME_ID = 0x01
LORA_SETTINGS_ID = 0x02

def send_message(serial_port, baud_rate, message, message_id):
    # Initialize serial port
    try:
        ser = serial.Serial(
            port=serial_port,
            baudrate=baud_rate,
            bytesize=serial.EIGHTBITS,
            parity=serial.PARITY_NONE,
            stopbits=serial.STOPBITS_ONE,
            timeout=1
        )
        print(f"Opened serial port {serial_port} at {baud_rate} baud")
    except serial.SerialException as e:
        print(f"Failed to open serial port: {e}")
        return

    try:
        # Serialize the message
        serialized_data = message.SerializeToString()
        # Prepend message ID
        data_to_send = bytes([message_id]) + serialized_data
        print(f"Serialized data with ID 0x{message_id:02X} ({len(data_to_send)} bytes): {data_to_send.hex()}")

        # Send the data over serial
        ser.write(data_to_send)
        print(f"Sent message with ID 0x{message_id:02X}")

        # Wait briefly to ensure STM32 processes data
        time.sleep(0.1)

        # Wait up to 1 second for response
        print("Waiting for response...")
        start_time = time.time()
        response = b""
        while (time.time() - start_time) < 1.0:
            chunk = ser.read(256)
            if chunk:
                response += chunk
            if response:
                break
            time.sleep(0.01)

        if response:
            print(f"Received response ({len(response)} bytes): {response.hex()}")
            if len(response) >= 1:
                received_id = response[0]
                payload = response[1:]
                print(f"Received message ID: 0x{received_id:02X}")
                try:
                    if received_id == LORA_FRAME_ID:
                        echoed_frame = lora_frame_pb2.LoRaFrame()
                        echoed_frame.ParseFromString(payload)
                        print("Deserialized LoRaFrame:")
                        print(f"  obc_state: {echoed_frame.obc_state}")
                        print(f"  gps_lat: {echoed_frame.gps_lat}")
                        print(f"  gps_long: {echoed_frame.gps_long}")
                        print(f"  dc_time: {echoed_frame.dc_time}")
                    elif received_id == LORA_SETTINGS_ID:
                        echoed_settings = lora_frame_pb2.LoRaSettings()
                        echoed_settings.ParseFromString(payload)
                        print("Deserialized LoRaSettings:")
                        print(f"  mode: {echoed_settings.mode}")
                        print(f"  threshold: {echoed_settings.threshold}")
                    else:
                        print(f"Unknown message ID: 0x{received_id:02X}")
                except Exception as e:
                    print(f"Failed to deserialize payload: {e}")
            else:
                print("Response too short to contain ID")
        else:
            print("No response received from STM32 within 1 second")

    except EncodeError as e:
        print(f"Failed to serialize message: {e}")
    except serial.SerialException as e:
        print(f"Failed to send data over serial: {e}")
    finally:
        ser.close()
        print("Closed serial port")

if __name__ == "__main__":
    # Configure serial port
    SERIAL_PORT = "COM3"  # Replace with your port (e.g., '/dev/ttyUSB0')
    BAUD_RATE = 115200

    # Send LoRaFrame
    lora_frame = lora_frame_pb2.LoRaFrame()
    lora_frame.obc_state = 1
    lora_frame.dc_time = 123456
    lora_frame.flight_time = 7890
    lora_frame.mcb_battery = 3.7
    lora_frame.gps_lat = 40.7128
    lora_frame.gps_long = -74.0060
    lora_frame.gps_sat = 8
    lora_frame.mcb_altitude = 1000.5
    lora_frame.mcb_velocity = 25.3
    lora_frame.mcb_temperature = 22
    lora_frame.euler_fi = 0.1
    lora_frame.euler_psi = 0.2
    lora_frame.euler_theta = 0.3
    lora_frame.recov_pressure_1 = 1013
    lora_frame.recov_pressure_2 = 1012
    lora_frame.recov_byte_data = 0xDEADBEEF
    lora_frame.pitot_battery = 3.5
    lora_frame.pitot_altitude = 950
    lora_frame.pitot_velocity = 20
    lora_frame.pitot_temperature = 21
    lora_frame.mval_battery = 3.6
    lora_frame.mval_byte_data = 0xCAFEBABE
    lora_frame.vent_battery = 3.4
    lora_frame.tank_pressure = 50.0
    lora_frame.vent_byte_data = 0x12345678
    lora_frame.tanwa_battery = 3.8
    lora_frame.tanwa_byte_data = 0x87654321
    lora_frame.tanwa_state = 2
    lora_frame.rocket_weight = 100.5
    lora_frame.tank_weight = 20.3
    lora_frame.temperature1 = 23.5
    lora_frame.temperature2 = 24.0
    lora_frame.pressure = 1013.25
    lora_frame.payload_battery = 3.9
    lora_frame.esp_now_byte_data = 0xAABBCCDD
    lora_frame.errors = 0
    send_message(SERIAL_PORT, BAUD_RATE, lora_frame, LORA_FRAME_ID)

    # Send LoRaSettings
    lora_settings = lora_frame_pb2.LoRaSettings()
    lora_settings.mode = 2
    lora_settings.threshold = 1.5
    lora_settings.max_altitude = 5000
    send_message(SERIAL_PORT, BAUD_RATE, lora_settings, LORA_SETTINGS_ID)