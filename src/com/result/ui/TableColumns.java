package com.result.ui;

import com.result.model.LetterGrade;
import com.result.util.DisplayFormats;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableColumn.CellDataFeatures;
import javafx.util.Callback;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.Function;

final class TableColumns {

    // Sorts numbers formatted by DisplayFormats by value, with blanks and dashes first.
    static final Comparator<String> NUMERIC_ORDER = TableColumns::compareNumbers;

    // Sorts dates formatted by DisplayFormats in calendar order, with anything else first.
    static final Comparator<String> DATE_ORDER = Comparator.comparing(TableColumns::parseDate, Comparator.nullsFirst(Comparator.naturalOrder()));

    // Sorts grade symbols from A+ down, with pending results first.
    static final Comparator<String> GRADE_ORDER = Comparator.comparingInt(TableColumns::rankGrade);

    private static final int PENDING_GRADE_RANK = -1;

    private TableColumns() {}

    static <S> Callback<CellDataFeatures<S, String>, ObservableValue<String>> textValue(Function<S, String> textOfRow) {
        return cell -> new ReadOnlyStringWrapper(textOfRow.apply(cell.getValue()));
    }

    static <S, T> Callback<CellDataFeatures<S, T>, ObservableValue<T>> objectValue(Function<S, T> valueOfRow) {
        return cell -> new ReadOnlyObjectWrapper<>(valueOfRow.apply(cell.getValue()));
    }

    /**
     * Numbers the rows 1, 2, 3, and so on, whatever the sort order.
     */
    static <S> void showRowNumbers(TableColumn<S, Void> column) {
        column.setCellFactory(numberColumn -> new TableCell<S, Void>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : String.valueOf(getIndex() + 1));
            }
        });
    }

    private static int compareNumbers(String left, String right) {
        Optional<BigDecimal> leftNumber = DisplayFormats.parseNumber(left);
        Optional<BigDecimal> rightNumber = DisplayFormats.parseNumber(right);
        if (!leftNumber.isPresent() || !rightNumber.isPresent()) {
            return Boolean.compare(leftNumber.isPresent(), rightNumber.isPresent());
        }

        return leftNumber.get().compareTo(rightNumber.get());
    }

    private static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text, DisplayFormats.DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static int rankGrade(String symbol) {
        return LetterGrade.fromSymbol(symbol).map(LetterGrade::ordinal).orElse(PENDING_GRADE_RANK);
    }
}
