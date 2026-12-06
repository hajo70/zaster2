package de.spricom.zaster2.views.okx;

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
import de.spricom.zaster2.entities.OkxBillDetailsEntity;
import de.spricom.zaster2.repository.OkxBillDetailsRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static de.spricom.zaster2.views.GridSupport.*;

@PageTitle("OKX Bill Details")
@Route("okx-bill-details")
@Menu(order = 30, icon = "vaadin:invoice")
public class OkxBillDetailsView extends VerticalLayout {

    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "ts", "billId");

    private final OkxBillDetailsRepository repository;
    private final Grid<OkxBillDetailsEntity> grid = new Grid<>(OkxBillDetailsEntity.class, false);
    private final Span count = new Span();
    private final ConfigurableFilterDataProvider<OkxBillDetailsEntity, Void, Specification<OkxBillDetailsEntity>> dataProvider;

    private final DatePicker fromDate = new DatePicker("From");
    private final DatePicker toDate = new DatePicker("To");
    private final ComboBox<String> ccy;
    private final ComboBox<String> instType;
    private final ComboBox<String> type;
    private final ComboBox<String> subType;
    private final TextField instId = new TextField("Instrument");

    public OkxBillDetailsView(OkxBillDetailsRepository repository) {
        this.repository = repository;
        this.ccy = comboBox("Currency", repository.findDistinctCcys());
        this.instType = comboBox("Inst. Type", repository.findDistinctInstTypes());
        this.type = labeledComboBox("Type", repository.findDistinctTypes(), OkxBillTypes::typeLabel);
        this.subType = labeledComboBox("Sub Type", repository.findDistinctSubTypes(), OkxBillTypes::subTypeLabel);

        CallbackDataProvider<OkxBillDetailsEntity, Specification<OkxBillDetailsEntity>> callback =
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
        addTimestampColumn(grid, "ts", "Time", OkxBillDetailsEntity::getTs);
        addTextColumn(grid, "ccy", "Ccy", OkxBillDetailsEntity::getCcy);
        addTextColumn(grid, "instType", "Inst. Type", OkxBillDetailsEntity::getInstType);
        addTextColumn(grid, "instId", "Instrument", OkxBillDetailsEntity::getInstId);
        addTextColumn(grid, "type", "Type", OkxBillDetailsEntity::getType);
        addTextColumn(grid, "subType", "Sub Type", OkxBillDetailsEntity::getSubType);
        addNumberColumn(grid, "balChg", "Bal. Change", OkxBillDetailsEntity::getBalChg);
        addNumberColumn(grid, "bal", "Balance", OkxBillDetailsEntity::getBal);
        addNumberColumn(grid, "sz", "Size", OkxBillDetailsEntity::getSz);
        addNumberColumn(grid, "px", "Price", OkxBillDetailsEntity::getPx);
        addNumberColumn(grid, "fee", "Fee", OkxBillDetailsEntity::getFee);
        addNumberColumn(grid, "pnl", "PnL", OkxBillDetailsEntity::getPnl);
        addNumberColumn(grid, "interest", "Interest", OkxBillDetailsEntity::getInterest);
        addNumberColumn(grid, "posBalChg", "Pos. Bal. Change", OkxBillDetailsEntity::getPosBalChg);
        addNumberColumn(grid, "posBal", "Pos. Balance", OkxBillDetailsEntity::getPosBal);
        addTextColumn(grid, "mgnMode", "Margin Mode", OkxBillDetailsEntity::getMgnMode);
        addTextColumn(grid, "execType", "Exec Type", OkxBillDetailsEntity::getExecType);
        addTimestampColumn(grid, "fillTime", "Fill Time", OkxBillDetailsEntity::getFillTime);
        addTextColumn(grid, "from", "From", OkxBillDetailsEntity::getFrom);
        addTextColumn(grid, "to", "To", OkxBillDetailsEntity::getTo);
        addTextColumn(grid, "notes", "Notes", OkxBillDetailsEntity::getNotes);
        addTextColumn(grid, "billId", "Bill Id", OkxBillDetailsEntity::getBillId);
        addTextColumn(grid, "ordId", "Order Id", OkxBillDetailsEntity::getOrdId);
        addTextColumn(grid, "tradeId", "Trade Id", OkxBillDetailsEntity::getTradeId);
        grid.getColumns().forEach(col -> col.setAutoWidth(true).setResizable(true));
        grid.setMultiSort(true);
        grid.setItems(dataProvider);
    }

    private HorizontalLayout createFilters() {
        instId.setClearButtonVisible(true);
        instId.setValueChangeMode(ValueChangeMode.LAZY);

        fromDate.addValueChangeListener(e -> refresh());
        toDate.addValueChangeListener(e -> refresh());
        ccy.addValueChangeListener(e -> refresh());
        instType.addValueChangeListener(e -> refresh());
        type.addValueChangeListener(e -> refresh());
        subType.addValueChangeListener(e -> refresh());
        instId.addValueChangeListener(e -> refresh());

        HorizontalLayout filters = new HorizontalLayout(fromDate, toDate, ccy, instType, type, subType, instId, count);
        filters.setAlignItems(Alignment.BASELINE);
        filters.setWrap(true);
        return filters;
    }

    private void refresh() {
        Specification<OkxBillDetailsEntity> spec = createSpecification(
                fromDate.getValue(), toDate.getValue(), ccy.getValue(), instType.getValue(),
                type.getValue(), subType.getValue(), instId.getValue());
        dataProvider.setFilter(spec);
        count.setText(repository.count(spec) + " records");
    }

    private static Specification<OkxBillDetailsEntity> createSpecification(
            LocalDate from, LocalDate to, String ccy, String instType,
            String type, String subType, String instId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            addDateRange(predicates, cb, root, "ts", from, to);
            addEquals(predicates, cb, root, "ccy", ccy);
            addEquals(predicates, cb, root, "instType", instType);
            addEquals(predicates, cb, root, "type", type);
            addEquals(predicates, cb, root, "subType", subType);
            addContains(predicates, cb, root, "instId", instId);
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
