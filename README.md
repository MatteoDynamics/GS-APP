# Ground Station

![Version](https://img.shields.io/badge/version-0.1.0-blue.svg)
![Java](https://img.shields.io/badge/Java-17-orange.svg)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.4-green.svg)
![JavaFX](https://img.shields.io/badge/JavaFX-17.0.2-red.svg)

System stacji naziemnej do komunikacji z rakietą sondującą R7 w kole naukowym PWr in Space.

## 📋 Spis treści

- [Opis projektu](#opis-projektu)
- [Wymagania projektowe](#wymagania-projektowe)
- [Architektura systemu](#architektura-systemu)
- [Technologie](#technologie)
- [Struktura projektu](#struktura-projektu)
- [Interfejs użytkownika](#interfejs-użytkownika)
- [Protokół komunikacyjny](#protokół-komunikacyjny)
- [Moduły funkcjonalne](#moduły-funkcjonalne)
- [Instalacja i uruchomienie](#instalacja-i-uruchomienie)
- [Testowanie](#testowanie)
- [Autorzy](#autorzy)

## 📖 Opis projektu

Ground Station to kompleksowy system stacji naziemnej zaprojektowany do komunikacji z rakietą sondującą R7 wyposażoną w moduł telemetryczny. Aplikacja umożliwia odbieranie danych telemetrycznych, wyświetlanie pozycji rakiety na mapie w czasie rzeczywistym, monitorowanie parametrów lotu oraz sterowanie sekwencją startową.

System wykorzystuje komunikację przez port szeregowy UART do łączenia się z stm32 z modułem radiowym operującym na częstotliwościach UHF (868 MHz i 915 MHz) z modulacją LoRa. Dane są standaryzowane przy użyciu Protocol Buffers, co zapewnia niezawodność transmisji.


## 🚀 Wymagania projektowe

- **#010** Aplikacja z interfejsem GUI pokazującym dane i pozycję rakiety
- **#020** Płytka komunikacyjna operująca na częstotliwości UHF 868 MHz i 915 MHz
- **#030** Panel operatora z mechanicznymi przełącznikami
  - **#031** Przełączniki mechaniczne w panelu operatora
  - **#032** Panel operatora zawierający przełączniki Safe-arm, przycisk zapłonu, diody stanu
- **#040** Wewnętrzne redundantne źródło zasilania
- **#050** Czas pracy na baterii minimum 8h
- **#060** Zasilanie z baterii wewnętrznej lub przez port USB
- **#070** Kompatybilność z anteną SAR
- **#080** Wodoszczelna obudowa
- **#090** Procesor oparty na architekturze ARM
- **#100** Własny frontend RF (np. dopasowanie impedancji)
- **#110** Modulacja sygnału w standardzie LoRa
- **#120** Płytki PCB zaprojektowane w Altium Designer, co najmniej 4 warstwy
- **#130** Możliwość obsługi 2 anten
- **#140** Standaryzacja pakietów danych (np. Protocol Buffers)

## 🏗️ Architektura systemu

System Ground Station składa się z dwóch głównych komponentów:
1. **Aplikacja desktopowa** - interfejs użytkownika, przetwarzanie i wizualizacja danych, logika biznesowa
2. **Moduł sprzętowy** - układ elektroniczny z mikrokontrolerem STM32, modułem LoRa, antenami i zasilaniem

Komunikacja między komponentami odbywa się przez port szeregowy UART.

## 🧩 PCB

Poniżej znajdują się zdjęcia schematów oraz projektu PCB:

### Schematy
<img src="sch1.png" width="50%">
<img src="sch2.png" width="50%">

### Płytki PCB
<img src="pcb1.jpg" width="50%">
<img src="pcb2.jpg" width="50%">


### Diagram komponentów:

```
+----------------------+         +------------------------+
|  Aplikacja Desktop   |         |   Moduł Sprzętowy      |
|  (Java + JavaFX)     |         |   (STM32 + LoRa)       |
|                      |  UART   |                        |
|  [Interfejs użytk.]<-|-------->|<-[Moduł LoRa]--+       |
|  [Usługi danych]     |         |                |       |
|  [Baza danych]       |         |                v       |
|  [Moduł komunikacji] |         |           [Anteny UHF] |
+----------------------+         +------------------------+
                                          ^
                                          |
                                 +------------------+
                                 | Rakieta R7       |
                                 | [Moduł telemetr.]|
                                 +------------------+
```

## 🛠️ Technologie

### Aplikacja desktopowa:
- **Język**: Java 17
- **Framework aplikacji**: Spring Boot 3.4.4
- **Interfejs użytkownika**: JavaFX 17.0.2
- **Obsługa portu szeregowego**: jSerialComm 2.9.3
- **Standaryzacja danych**: Protocol Buffers 3.22.3
- **Wykresy**: JFreeChart 1.5.4
- **Mapy**: JXMapViewer2 2.6
- **Baza danych**: H2 Database (embedded)
- **Zarządzanie projektem**: Maven


### Moduł sprzętowy:
- **Mikrokontroler**: STM32.... 
- **Moduł radiowy**: LoRa 868/915 MHz
- **PCB Design**: Altium Designer
- **Programowanie**: C/C++

## 📁 Struktura projektu

```
src/main/java/pl/pwr/groundstation/
├── GroundstationApplication.java    # Główna klasa aplikacji
├── controller/                      # Kontrolery UI
│   ├── MainController.java
│   
│   
├── model/                           # Modele danych
│   
│    
│   
│   
├── service/                         # Usługi biznesowe
│   
│   
│   
│   
├── communication/                   # Obsługa komunikacji
│    
│   
│   
│   
│       
├── repository/                      # Dostęp do danych
│   
│   
├── config/                          # Konfiguracje Spring
│   └── AppConfig.java
└── util/                            # Klasy pomocnicze
    ├──
    

src/main/resources/
├── fxml/                            # Pliki układu UI
│   ├── main.fxml
│   ├── 
│   └── 
├── css/                             # Style
│   └── styles.css
├── images/                          # Obrazy i ikony
├── application.properties           # Konfiguracja Spring Boot
```

## 📊 Interfejs użytkownika

Interfejs użytkownika Ground Station składa się z kilku głównych komponentów:

1. **Panel kontrolny** - zaawansowany pasek narzędzi zawierający:
   - Wybór i konfigurację portu szeregowego
   - Przyciski do zarządzania połączeniem
   - Panel bezpieczeństwa z funkcjami ARM/DISARM
   - Wskaźniki stanu systemu i połączenia

2. **Panel telemetryczny** - wyświetla bieżące dane z rakiety:
   - Wysokość, prędkość, przyspieszenie
   - Temperatura, ciśnienie, inne parametry środowiskowe
   - Poziom baterii i stan systemów
   - Wykresy zmian parametrów w czasie rzeczywistym

3. **Panel mapy** - wizualizacja pozycji i trajektorii rakiety:
   - Mapa z aktualną pozycją rakiety
   - Ślad trajektorii lotu
   - Informacje o współrzędnych geograficznych
   - Dane GPS (prędkość, wysokość, liczba satelitów)

4. **Panel logów** - rejestrowanie wszystkich zdarzeń:
   - Logi komunikacji
   - Ostrzeżenia i błędy
   - Historia komend
   - Filtrowanie i wyszukiwanie wpisów

5. **Panel operatora** - zarządzanie misją:
   - Przyciski do sterowania sekwencją startową
   - Konfiguracja parametrów misji
   - Przyciski bezpieczeństwa (w tym przycisk ABORT)

![Mockup interfejsu](https://via.placeholder.com/800x600?text=Mockup+Interfejsu+Użytkownika)

## 🔄 Protokół komunikacyjny

Komunikacja między stacją naziemną a rakietą odbywa się przy użyciu protokołu binarnego opartego na Protocol Buffers. Format pakietu danych:

```
+----------------+----------------+--------------------+----------------+
| Header (4B)    | Type (1B)      | Payload (Variable) | Checksum (2B)  |
+----------------+----------------+--------------------+----------------+
```

- **Header**: Stały ciąg bajtów oznaczający początek pakietu (0xAA, 0x55, 0xAA, 0x55)
- **Type**: Typ pakietu (Telemetria, GPS, Status, Komenda)
- **Payload**: Dane w formacie Protocol Buffers
- **Checksum**: Suma kontrolna CRC-16

### Typy pakietów:
1. **Telemetria (0x01)** - podstawowe dane telemetryczne
2. **GPS (0x02)** - dane lokalizacyjne
3. **Status (0x03)** - stan systemów rakiety
4. **Command (0x04)** - komendy wysyłane do rakiety
5. **Acknowledgment (0x05)** - potwierdzenie odbioru komendy

### Przykładowe komendy:
- `STATUS` - zapytanie o bieżący stan
- `ARM` - uzbrojenie systemu
- `DISARM` - rozbrojenie systemu
- `SET_PARAM` - ustawienie parametru
- `GET_PARAM` - odczyt parametru
- `ABORT` - przerwanie misji

## 🧩 Moduły funkcjonalne

### 1. Moduł komunikacji
- Obsługa portu szeregowego UART
- Implementacja protokołu komunikacyjnego
- Buforowanie i kolejkowanie wiadomości
- Wykrywanie i obsługa błędów transmisji

### 2. Moduł telemetrii
- Przetwarzanie danych telemetrycznych
- Analiza parametrów lotu
- Wykrywanie sytuacji awaryjnych
- Generowanie statystyk i raportów

### 3. Moduł GPS
- Przetwarzanie danych lokalizacyjnych
- Obliczanie trajektorii
- Prognozowanie lądowania
- Integracja z systemem map

### 4. Moduł bezpieczeństwa
- Implementacja procedur ARM/DISARM
- Monitorowanie stanu rakiety
- Procedury awaryjne
- Protokół bezpieczeństwa misji

### 5. Moduł UI
- Interaktywny interfejs użytkownika
- Wizualizacja danych
- Obsługa zdarzeń użytkownika
- Responsywność interfejsu

### 6. Moduł logowania
- Rejestrowanie zdarzeń systemowych
- Zapis historii komunikacji
- Eksport logów do pliku
- Analiza problemów

## 🖥️ Instalacja i uruchomienie

### Wymagania systemowe:

### Instalacja:



### Konfiguracja:

Aplikacja domyślnie używa pliku `application.properties` do konfiguracji. Wybrane parametry:

```properties
# Port szeregowy
serial.baudrate=9600
serial.databits=8
serial.stopbits=1
serial.parity=0

# Baza danych
spring.datasource.url=jdbc:h2:file:./data/groundstation
spring.datasource.username=sa
spring.datasource.password=password

# Logowanie
logging.level.pl.pwr.groundstation=INFO
logging.file.name=logs/groundstation.log
```

## 🧪 Testowanie

### Testy z użyciem płytki STM32L476 Nucleo:

1. Podłącz płytkę STM32L476 Nucleo do komputera przez USB
2. Załaduj oprogramowanie testowe na płytkę
3. Uruchom aplikację Ground Station
4. Wybierz odpowiedni port szeregowy
5. Naciśnij "Połącz"

Płytka będzie wysyłać symulowane dane telemetryczne i GPS, pozwalając na testowanie funkcjonalności aplikacji bez dostępu do faktycznej rakiety.

### Przeprowadzanie testów:
1. **Testy komunikacji** - sprawdzenie stabilności połączenia UART
2. **Testy telemetrii** - weryfikacja poprawności przetwarzania danych
3. **Testy GPS** - sprawdzenie dokładności wyświetlania pozycji
4. **Testy obciążeniowe** - sprawdzenie wydajności przy dużej ilości danych
5. **Testy bezpieczeństwa** - weryfikacja procedur awaryjnych

## 👥 Autorzy

Projekt realizowany w ramach kursu "Projekt Zespołowy" przez:
- Mateusz Kłosiński
- Patryk Kowalski
- Michał Węgrzynowski
