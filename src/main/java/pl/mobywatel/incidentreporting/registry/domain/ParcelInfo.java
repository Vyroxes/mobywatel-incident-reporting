package pl.mobywatel.incidentreporting.registry.domain;

import java.util.regex.Pattern;

public record ParcelInfo(
        String parcelId,
        String parcelNumber,
        String voivodeship,
        String county,
        String municipality
) {

    private static final int VOIVODESHIP_CODE_LENGTH = 2;
    private static final int COUNTY_CODE_LENGTH = 4;
    private static final int MUNICIPALITY_CODE_LENGTH = 6;
    private static final String FIRST_CITY_COUNTY_NUMBER = "61";
    private static final Pattern CITY_DISTRICT = Pattern.compile("^\\d{6}_[89]");
    private static final String WHOLE_CITY_NUMBER = "01";

    public String voivodeshipCode() {
        return parcelId.substring(0, VOIVODESHIP_CODE_LENGTH);
    }

    public String countyCode() {
        return parcelId.substring(0, COUNTY_CODE_LENGTH);
    }

    public String municipalityCode() {
        return isInCityDistrict() ? countyCode() + WHOLE_CITY_NUMBER
                : parcelId.substring(0, MUNICIPALITY_CODE_LENGTH);
    }

    public boolean isInCityWithCountyRights() {
        return countyCode().substring(VOIVODESHIP_CODE_LENGTH).compareTo(FIRST_CITY_COUNTY_NUMBER) >= 0;
    }

    private boolean isInCityDistrict() {
        return CITY_DISTRICT.matcher(parcelId).lookingAt();
    }
}