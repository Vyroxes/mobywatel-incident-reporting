package pl.mobywatel.incidentreporting.institution.infrastructure.jst;

import static org.assertj.core.api.Assertions.assertThat;

import pl.mobywatel.incidentreporting.institution.domain.InstitutionDraft;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKey;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.junit.jupiter.api.Test;

class JstDirectoryParserTest {

    private static final List<String> HEADER = List.of("Kod_TERYT", "nazwa_samorządu", "Województwo", "Powiat",
            "typ_JST", "nazwa_urzędu_JST", "ogólny adres poczty elektronicznej", "ESP",
            "adres doręczeń elektroniczny");
    private static final String ELECTRONIC_ADDRESS = "AE:PL-22750-91261-BRSFS-20";
    private static final String ELECTRONIC_ADDRESS_AS_IN_DIRECTORY = "AE: PL-22750-91261-BRSFS-20 ";

    @Test
    void mapsMunicipalitiesCountiesAndCitiesWithCountyRights() throws IOException {
        // given
        var xls = workbook(
                row(2610053, "GMW", "Urząd Miasta i Gminy w Suchedniowie", "Sekretariat@Suchedniow.pl"),
                row(2610000, "P", "Starostwo Powiatowe w Skarżysku-Kamiennej", "starostwo@skarzysko.powiat.pl"),
                row(2661011, "MNP", "Urząd Miasta Kielce", "sekretariat@um.kielce.pl"),
                row(1465011, "dzielnica", "Urząd Dzielnicy", "dzielnica@um.warszawa.pl"));

        // when
        var drafts = JstDirectoryParser.parse(xls);

        // then
        assertThat(drafts).isEqualTo(List.of(
                draft(InstitutionKind.MUNICIPALITY, "261005", "Urząd Miasta i Gminy w Suchedniowie",
                        "sekretariat@suchedniow.pl"),
                draft(InstitutionKind.COUNTY, "2610", "Starostwo Powiatowe w Skarżysku-Kamiennej",
                        "starostwo@skarzysko.powiat.pl"),
                draft(InstitutionKind.MUNICIPALITY, "266101", "Urząd Miasta Kielce", "sekretariat@um.kielce.pl"),
                draft(InstitutionKind.COUNTY, "2661", "Urząd Miasta Kielce", "sekretariat@um.kielce.pl")));
    }

    private static InstitutionDraft draft(InstitutionKind kind, String areaKey, String name, String email) {
        return new InstitutionDraft(InstitutionKey.of(kind, areaKey), name, email, ELECTRONIC_ADDRESS,
                InstitutionSource.JST_IMPORT);
    }

    private static Object[] row(long teryt, String type, String office, String email) {
        return new Object[]{teryt, type, office, email};
    }

    private static byte[] workbook(Object[]... rows) throws IOException {
        try (var workbook = new HSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet();
            var header = sheet.createRow(0);
            for (var i = 0; i < HEADER.size(); i++) {
                header.createCell(i).setCellValue(HEADER.get(i));
            }
            for (var r = 0; r < rows.length; r++) {
                var row = sheet.createRow(r + 1);
                row.createCell(0).setCellValue(((Long) rows[r][0]).doubleValue());
                row.createCell(4).setCellValue((String) rows[r][1]);
                row.createCell(5).setCellValue((String) rows[r][2]);
                row.createCell(6).setCellValue((String) rows[r][3]);
                row.createCell(8).setCellValue(ELECTRONIC_ADDRESS_AS_IN_DIRECTORY);
            }
            workbook.write(output);
            return output.toByteArray();
        }
    }
}