package pl.pwr.groundstation.model;

public enum MissionPhase {
    ON_HOLD, // Zawieszenie wszystkich dzialan tylko abort aktywny
    FILLING, // Aktywne funkcjonalności zwiazane z tankowaniem, Otwórz/zamknij zawór N20, i rozcisnieniuj
    PRESSURIZE, // Aktywne komendy do Azotu podobne jak w State1
    PREPARE_TO_LUNCH, // Tankowanie się zakończyło, odłączamy w tym momencie szybkozłącza
    READY_TO_LAUNCH, // Armujemy I odpalamy w tym momencie zapalniki
    LIFTOFF, // Rakieta leci
    BURNOUT, // Rakieta osiągnęła apogeum
    FIRST_STAGE_RECOVERY, // pierwszy spadochron wystrzelił
    SECOND_STAGE_RECOVERY, // 2 ,  główny spadochron wystrzelił
    ABORT,
    ON_GROUND,  // Przerwanie misji
}
