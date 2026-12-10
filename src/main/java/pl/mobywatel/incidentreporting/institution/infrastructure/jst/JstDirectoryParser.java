package pl.mobywatel.incidentreporting.institution.infrastructure.jst;

import static pl.mobywatel.incidentreporting.institution.domain.InstitutionKind.COUNTY;
import static pl.mobywatel.incidentreporting.institution.domain.InstitutionKind.MUNICIPALITY;
import static pl.mobywatel.incidentreporting.institution.domain.InstitutionKind.VOIVODESHIP;
import static pl.mobywatel.incidentreporting.institution.domain.InstitutionSource.JST_IMPORT;
import static java.util.Locale.ROOT;

import pl.mobywatel.incidentreporting.institution.domain.InstitutionDraft;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKey;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import lombok.experimental.UtilityClass;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;

@UtilityClass
class JstDirectoryParser {

    private static final int TERYT_LENGTH = 7;
    private static final int MUNICIPALITY_CODE_LENGTH = 6;
    private static final int COUNTY_CODE_LENGTH = 4;
    private static final int VOIVODESHIP_CODE_LENGTH = 2;
    private static final String MISSING_COLUMN = "Column not found in JST directory: %s";

    static List<InstitutionDraft> parse(byte[] xls) {
        try (var workbook = new HSSFWorkbook(new ByteArrayInputStream(xls))) {
            return parse(workbook.getSheetAt(0));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<InstitutionDraft> parse(Sheet sheet) {
        var columns = columnsOf(sheet.getRow(sheet.getFirstRowNum()));
        return IntStream.rangeClosed(sheet.getFirstRowNum() + 1, sheet.getLastRowNum())
                .mapToObj(sheet::getRow).filter(Objects::nonNull)
                .flatMap(row -> draftsOf(row, columns).stream())
                .toList();
    }

    private static JstColumns columnsOf(Row header) {
        return new JstColumns(column(header, name -> name.contains("teryt")),
                column(header, name -> name.startsWith("typ")), column(header, name -> name.startsWith("nazwa_urz")),
                column(header, name -> name.contains("poczty elektron")),
                column(header, name -> name.contains("dor") && name.contains("elektron")));
    }

    private static List<InstitutionDraft> draftsOf(Row row, JstColumns columns) {
        return terytOf(text(row, columns.teryt()))
                .map(teryt -> kindsOf(text(row, columns.type())).stream()
                        .map(kind -> draft(kind, teryt, row, columns)).toList())
                .orElse(List.of());
    }

    private static List<InstitutionKind> kindsOf(String type) {
        return switch (type.toUpperCase(ROOT)) {
            case "GM", "GW", "GMW" -> List.of(MUNICIPALITY);
            case "P" -> List.of(COUNTY);
            case "MNP" -> List.of(MUNICIPALITY, COUNTY);
            case "W" -> List.of(VOIVODESHIP);
            default -> List.of();
        };
    }

    private static InstitutionDraft draft(InstitutionKind kind, String teryt, Row row, JstColumns columns) {
        return new InstitutionDraft(InstitutionKey.of(kind, areaKeyOf(kind, teryt)), text(row, columns.officeName()),
                text(row, columns.email()), text(row, columns.electronicAddress()), JST_IMPORT);
    }

    private static String areaKeyOf(InstitutionKind kind, String teryt) {
        return switch (kind) {
            case MUNICIPALITY -> teryt.substring(0, MUNICIPALITY_CODE_LENGTH);
            case COUNTY -> teryt.substring(0, COUNTY_CODE_LENGTH);
            default -> teryt.substring(0, VOIVODESHIP_CODE_LENGTH);
        };
    }

    private static Optional<String> terytOf(String raw) {
        var digits = raw.replaceAll("\\.0+$", "").replaceAll("\\D", "");
        if (digits.isEmpty() || digits.length() > TERYT_LENGTH) {
            return Optional.empty();
        }
        return Optional.of("0".repeat(TERYT_LENGTH - digits.length()) + digits);
    }

    private static int column(Row header, Predicate<String> matches) {
        return IntStream.range(header.getFirstCellNum(), header.getLastCellNum())
                .filter(index -> matches.test(text(header, index).toLowerCase(ROOT)))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(MISSING_COLUMN.formatted(matches)));
    }

    private static String text(Row row, int index) {
        var cell = row.getCell(index);
        return cell == null ? "" : textOf(cell);
    }

    private static String textOf(Cell cell) {
        return switch (cell.getCellType()) {
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            default -> cell.toString().strip();
        };
    }
}