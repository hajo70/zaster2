package de.spricom.zaster2.views.bitget;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.CallbackDataProvider;
import com.vaadin.flow.data.provider.ConfigurableFilterDataProvider;
import com.vaadin.flow.data.provider.DataProvider;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import de.spricom.zaster2.entities.BitgetFinancialRecordEntity;
import de.spricom.zaster2.repository.BitgetFinancialRecordRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static de.spricom.zaster2.views.GridSupport.*;

@PageTitle("Bitget Financial Records")
@Route("bitget-financial-records")
@Menu(order = 20, icon = "vaadin:money-exchange")
public class BitgetFinancialRecordView extends VerticalLayout {

    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "ts");

    private final BitgetFinancialRecordRepository repository;
    private final Grid<BitgetFinancialRecordEntity> grid = new Grid<>(BitgetFinancialRecordEntity.class, false);
    private final Span count = new Span();
    private final ConfigurableFilterDataProvider<BitgetFinancialRecordEntity, Void, Specification<BitgetFinancialRecordEntity>> dataProvider;

    private final DatePicker fromDate = new DatePicker("From");
    private final DatePicker toDate = new DatePicker("To");
    private final ComboBox<String> category;
    private final ComboBox<String> coin;
    private final ComboBox<String> type;
    private final TextField symbol = new TextField("Symbol");

    public BitgetFinancialRecordView(BitgetFinancialRecordRepository repository) {
        this.repository = repository;
        this.category = comboBox("Category", repository.findDistinctCategories());
        this.coin = comboBox("Coin", repository.findDistinctCoins());
        this.type = comboBox("Type", repository.findDistinctTypes());

        CallbackDataProvider<BitgetFinancialRecordEntity, Specification<BitgetFinancialRecordEntity>> callback =
                DataProvider.fromFilteringCallbacks(
                        query -> repository.findAll(query.getFilter().orElseThrow(),
                                toPageable(query, DEFAULT_SORT)).stream(),
                        query -> (int) repository.count(query.getFilter().orElseThrow()));
        dataProvider = callback.withConfigurableFilter();

        setSizeFull();
        configureGrid();
        add(createFilters(), grid);
        refresh();
    }

    private void configureGrid() {
        grid.setSizeFull();
        grid.addThemeVariants(GridVariant.LUMO_COMPACT, GridVariant.LUMO_ROW_STRIPES);
        addTimestampColumn(grid, "ts", "Time", BitgetFinancialRecordEntity::getTs);
        addTextColumn(grid, "category", "Category", BitgetFinancialRecordEntity::getCategory);
        addTextColumn(grid, "symbol", "Symbol", BitgetFinancialRecordEntity::getSymbol);
        addTextColumn(grid, "coin", "Coin", BitgetFinancialRecordEntity::getCoin);
        addTextColumn(grid, "type", "Type", BitgetFinancialRecordEntity::getType);
        addTextColumn(grid, "positionType", "Position Type", BitgetFinancialRecordEntity::getPositionType);
        addNumberColumn(grid, "amount", "Amount", BitgetFinancialRecordEntity::getAmount);
        addNumberColumn(grid, "fee", "Fee", BitgetFinancialRecordEntity::getFee);
        addNumberColumn(grid, "balance", "Balance", BitgetFinancialRecordEntity::getBalance);
        addNumberColumn(grid, "positionAmount", "Position Amount", BitgetFinancialRecordEntity::getPositionAmount);
        addNumberColumn(grid, "positionBalance", "Position Balance", BitgetFinancialRecordEntity::getPositionBalance);
        addTextColumn(grid, "id", "Id", BitgetFinancialRecordEntity::getId);
        grid.getColumns().forEach(col -> col.setAutoWidth(true).setResizable(true));
        grid.setMultiSort(true);
        grid.setItems(dataProvider);
    }

    private HorizontalLayout createFilters() {
        symbol.setClearButtonVisible(true);
        symbol.setValueChangeMode(ValueChangeMode.LAZY);

        fromDate.addValueChangeListener(e -> refresh());
        toDate.addValueChangeListener(e -> refresh());
        category.addValueChangeListener(e -> refresh());
        coin.addValueChangeListener(e -> refresh());
        type.addValueChangeListener(e -> refresh());
        symbol.addValueChangeListener(e -> refresh());

        HorizontalLayout filters = new HorizontalLayout(fromDate, toDate, category, coin, type, symbol, count);
        filters.setAlignItems(Alignment.BASELINE);
        filters.setWrap(true);
        return filters;
    }

    private void refresh() {
        Specification<BitgetFinancialRecordEntity> spec = createSpecification(
                fromDate.getValue(), toDate.getValue(),
                category.getValue(), coin.getValue(), type.getValue(), symbol.getValue());
        dataProvider.setFilter(spec);
        count.setText(repository.count(spec) + " records");
    }

    private static Specification<BitgetFinancialRecordEntity> createSpecification(
            LocalDate from, LocalDate to, String category, String coin, String type, String symbol) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            addDateRange(predicates, cb, root, "ts", from, to);
            addEquals(predicates, cb, root, "category", category);
            addEquals(predicates, cb, root, "coin", coin);
            addEquals(predicates, cb, root, "type", type);
            addContains(predicates, cb, root, "symbol", symbol);
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
