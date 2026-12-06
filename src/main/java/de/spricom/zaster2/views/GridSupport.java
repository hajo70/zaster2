package de.spricom.zaster2.views;

import com.vaadin.flow.component.ItemLabelGenerator;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.data.provider.Query;
import com.vaadin.flow.function.ValueProvider;
import com.vaadin.flow.spring.data.VaadinSpringDataHelpers;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Helpers shared by the grid views: formatting, column setup, paging and criteria filters.
 */
public final class GridSupport {

    public static final ZoneId ZONE = ZoneId.of("Europe/Berlin");

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZONE);

    private GridSupport() {
    }

    public static String format(Instant instant) {
        return instant == null ? "" : TIMESTAMP_FORMAT.format(instant);
    }

    public static String format(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    public static <T> Grid.Column<T> addTimestampColumn(Grid<T> grid, String property, String header,
                                                        ValueProvider<T, Instant> getter) {
        return grid.addColumn(item -> format(getter.apply(item)))
                .setKey(property).setSortProperty(property).setHeader(header);
    }

    public static <T> Grid.Column<T> addNumberColumn(Grid<T> grid, String property, String header,
                                                     ValueProvider<T, BigDecimal> getter) {
        return grid.addColumn(item -> format(getter.apply(item)))
                .setKey(property).setSortProperty(property).setHeader(header)
                .setTextAlign(ColumnTextAlign.END);
    }

    public static <T> Grid.Column<T> addTextColumn(Grid<T> grid, String property, String header,
                                                   ValueProvider<T, ?> getter) {
        return grid.addColumn(getter)
                .setKey(property).setSortProperty(property).setHeader(header);
    }

    /**
     * Converts a Vaadin grid query to a Spring page request, falling back to the given sort.
     */
    public static Pageable toPageable(Query<?, ?> query, Sort defaultSort) {
        Sort sort = VaadinSpringDataHelpers.toSpringDataSort(query);
        if (sort.isUnsorted()) {
            sort = defaultSort;
        }
        return PageRequest.of(query.getPage(), query.getPageSize(), sort);
    }

    public static ComboBox<String> comboBox(String label, Collection<String> items) {
        ComboBox<String> comboBox = new ComboBox<>(label, items);
        comboBox.setClearButtonVisible(true);
        return comboBox;
    }

    /**
     * Combo box over codes that displays (and is sorted by) the label of each code.
     */
    public static ComboBox<String> labeledComboBox(String label, Collection<String> codes,
                                                   ItemLabelGenerator<String> labelGenerator) {
        List<String> sorted = codes.stream()
                .sorted(Comparator.comparing(labelGenerator::apply, String.CASE_INSENSITIVE_ORDER))
                .toList();
        ComboBox<String> comboBox = comboBox(label, sorted);
        comboBox.setItemLabelGenerator(labelGenerator);
        return comboBox;
    }

    public static void addEquals(List<Predicate> predicates, CriteriaBuilder cb, Root<?> root,
                                 String property, String value) {
        if (value != null && !value.isBlank()) {
            predicates.add(cb.equal(root.get(property), value));
        }
    }

    public static void addContains(List<Predicate> predicates, CriteriaBuilder cb, Root<?> root,
                                   String property, String value) {
        if (value != null && !value.isBlank()) {
            predicates.add(cb.like(cb.upper(root.get(property)), "%" + value.trim().toUpperCase() + "%"));
        }
    }

    public static void addDateRange(List<Predicate> predicates, CriteriaBuilder cb, Root<?> root,
                                    String property, LocalDate from, LocalDate to) {
        if (from != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get(property), from.atStartOfDay(ZONE).toInstant()));
        }
        if (to != null) {
            predicates.add(cb.lessThan(root.get(property), to.plusDays(1).atStartOfDay(ZONE).toInstant()));
        }
    }
}
