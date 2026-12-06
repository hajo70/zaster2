package de.spricom.zaster2.views.okx;

import java.util.Map;

/**
 * Names of OKX bill {@code type} and {@code subType} codes, as listed in the OKX v5 API docs
 * (GET /api/v5/account/bills). The docs now point to GET /api/v5/account/subtypes for the
 * authoritative list; codes missing here are shown as the plain code.
 */
public final class OkxBillTypes {

    private static final Map<String, String> TYPES = Map.ofEntries(
            Map.entry("1", "Transfer"),
            Map.entry("2", "Trade"),
            Map.entry("3", "Delivery"),
            Map.entry("4", "Forced repayment"),
            Map.entry("5", "Liquidation"),
            Map.entry("6", "Margin transfer"),
            Map.entry("7", "Interest deduction"),
            Map.entry("8", "Funding fee"),
            Map.entry("9", "ADL"),
            Map.entry("10", "Clawback"),
            Map.entry("11", "System token conversion"),
            Map.entry("12", "Strategy transfer"),
            Map.entry("13", "DDH"),
            Map.entry("14", "Block trade"),
            Map.entry("15", "Quick margin"),
            Map.entry("16", "Borrowing"),
            Map.entry("22", "Repay"),
            Map.entry("24", "Spread trading"),
            Map.entry("26", "Structured products"),
            Map.entry("27", "Convert"),
            Map.entry("28", "Easy convert"),
            Map.entry("29", "One-click repay"),
            Map.entry("30", "Simple trade"),
            Map.entry("32", "Move position"),
            Map.entry("33", "Loans"),
            Map.entry("34", "Settlement"),
            Map.entry("250", "Copy trader profit sharing expenses"),
            Map.entry("251", "Copy trader profit sharing refund"));

    private static final Map<String, String> SUB_TYPES = Map.ofEntries(
            Map.entry("1", "Buy"),
            Map.entry("2", "Sell"),
            Map.entry("3", "Open long"),
            Map.entry("4", "Open short"),
            Map.entry("5", "Close long"),
            Map.entry("6", "Close short"),
            Map.entry("9", "Interest deduction"),
            Map.entry("11", "Transfer in"),
            Map.entry("12", "Transfer out"),
            Map.entry("16", "Repay forcibly"),
            Map.entry("17", "Repay interest by borrowing forcibly"),
            Map.entry("100", "Partial liquidation close long"),
            Map.entry("101", "Partial liquidation close short"),
            Map.entry("102", "Partial liquidation buy"),
            Map.entry("103", "Partial liquidation sell"),
            Map.entry("104", "Liquidation long"),
            Map.entry("105", "Liquidation short"),
            Map.entry("106", "Liquidation buy"),
            Map.entry("107", "Liquidation sell"),
            Map.entry("110", "Liquidation transfer in"),
            Map.entry("111", "Liquidation transfer out"),
            Map.entry("112", "Delivery long"),
            Map.entry("113", "Delivery short"),
            Map.entry("114", "Forced repayment buy"),
            Map.entry("115", "Forced repayment sell"),
            Map.entry("117", "Delivery/exercise clawback"),
            Map.entry("118", "System token conversion transfer in"),
            Map.entry("119", "System token conversion transfer out"),
            Map.entry("125", "ADL close long"),
            Map.entry("126", "ADL close short"),
            Map.entry("127", "ADL buy"),
            Map.entry("128", "ADL sell"),
            Map.entry("131", "DDH buy"),
            Map.entry("132", "DDH sell"),
            Map.entry("160", "Manual margin increase"),
            Map.entry("161", "Manual margin decrease"),
            Map.entry("162", "Auto margin increase"),
            Map.entry("170", "Exercised"),
            Map.entry("171", "Counterparty exercised"),
            Map.entry("172", "Expired OTM"),
            Map.entry("173", "Funding fee expense"),
            Map.entry("174", "Funding fee income"),
            Map.entry("200", "System transfer in"),
            Map.entry("201", "Manually transfer in"),
            Map.entry("202", "System transfer out"),
            Map.entry("203", "Manually transfer out"),
            Map.entry("204", "Block trade buy"),
            Map.entry("205", "Block trade sell"),
            Map.entry("206", "Block trade open long"),
            Map.entry("207", "Block trade open short"),
            Map.entry("208", "Block trade close long"),
            Map.entry("209", "Block trade close short"),
            Map.entry("210", "Manual borrowing of quick margin"),
            Map.entry("211", "Manual repayment of quick margin"),
            Map.entry("212", "Auto borrow of quick margin"),
            Map.entry("213", "Auto repay of quick margin"),
            Map.entry("220", "Transfer in when using USDT to buy option"),
            Map.entry("221", "Transfer out when using USDT to buy option"),
            Map.entry("224", "Repayment transfer in"),
            Map.entry("225", "Repayment transfer out"),
            Map.entry("236", "Easy convert in"),
            Map.entry("237", "Easy convert out"));

    private OkxBillTypes() {
    }

    public static String typeLabel(String code) {
        return label(TYPES, code);
    }

    public static String subTypeLabel(String code) {
        return label(SUB_TYPES, code);
    }

    private static String label(Map<String, String> names, String code) {
        if (code == null) {
            return "";
        }
        String name = names.get(code);
        return name == null ? code : name + " (" + code + ")";
    }
}
