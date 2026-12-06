package de.spricom.zaster2.views.bitget;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.provider.CallbackDataProvider;
import com.vaadin.flow.data.provider.ConfigurableFilterDataProvider;
import com.vaadin.flow.data.provider.DataProvider;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import de.spricom.zaster2.entities.BitgetTaxRecordEntity;
import de.spricom.zaster2.repository.BitgetTaxRecordRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static de.spricom.zaster2.views.GridSupport.*;

@PageTitle("Bitget Tax Records")
@Route("bitget-tax-records")
@Menu(order = 25, icon = "vaadin:file-text-o")
public class BitgetTaxRecordView extends VerticalLayout {

    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "ts");

    private final BitgetTaxRecordRepository repository;
    private final Grid<BitgetTaxRecordEntity> grid = new Grid<>(BitgetTaxRecordEntity.class, false);
    private final Span count = new Span();
    private final ConfigurableFilterDataProvider<BitgetTaxRecordEntity, Void, Specification<BitgetTaxRecordEntity>> dataProvider;

    private final DatePicker fromDate = new DatePicker("From");
    private final DatePicker toDate = new DatePicker("To");
    private final ComboBox<String> bizType;
    private final ComboBox<String> coin;
    private final ComboBox<String> type;

    public BitgetTaxRecordView(BitgetTaxRecordRepository repository) {
        this.repository = repository;
        this.bizType = comboBox("Biz Type", repository.findDistinctBizTypes());
        this.coin = comboBox("Coin", repository.findDistinctCoins());
        this.type = comboBox("Type", repository.findDistinctTypes());

        CallbackDataProvider<BitgetTaxRecordEntity, Specification<BitgetTaxRecordEntity>> callback =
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
        addTimestampColumn(grid, "ts", "Time", BitgetTaxRecordEntity::getTs);
        addTextColumn(grid, "bizType", "Biz Type", BitgetTaxRecordEntity::getBizType);
        addTextColumn(grid, "coin", "Coin", BitgetTaxRecordEntity::getCoin);
        addTextColumn(grid, "type", "Type", BitgetTaxRecordEntity::getType);
        addNumberColumn(grid, "amount", "Amount", BitgetTaxRecordEntity::getAmount);
        addNumberColumn(grid, "fee", "Fee", BitgetTaxRecordEntity::getFee);
        addNumberColumn(grid, "balance", "Balance", BitgetTaxRecordEntity::getBalance);
        addTextColumn(grid, "id", "Id", BitgetTaxRecordEntity::getId);
        grid.getColumns().forEach(col -> col.setAutoWidth(true).setResizable(true));
        grid.setMultiSort(true);
        grid.setItems(dataProvider);
    }

    private HorizontalLayout createFilters() {
        fromDate.addValueChangeListener(e -> refresh());
        toDate.addValueChangeListener(e -> refresh());
        bizType.addValueChangeListener(e -> refresh());
        coin.addValueChangeListener(e -> refresh());
        type.addValueChangeListener(e -> refresh());

        HorizontalLayout filters = new HorizontalLayout(fromDate, toDate, bizType, coin, type, count);
        filters.setAlignItems(Alignment.BASELINE);
        filters.setWrap(true);
        return filters;
    }

    private void refresh() {
        Specification<BitgetTaxRecordEntity> spec = createSpecification(
                fromDate.getValue(), toDate.getValue(), bizType.getValue(), coin.getValue(), type.getValue());
        dataProvider.setFilter(spec);
        count.setText(repository.count(spec) + " records");
    }

    private static Specification<BitgetTaxRecordEntity> createSpecification(
            LocalDate from, LocalDate to, String bizType, String coin, String type) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            addDateRange(predicates, cb, root, "ts", from, to);
            addEquals(predicates, cb, root, "bizType", bizType);
            addEquals(predicates, cb, root, "coin", coin);
            addEquals(predicates, cb, root, "type", type);
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
