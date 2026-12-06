package de.spricom.zaster2.mapper;

import de.spricom.botlib.api.bitget.model.BitgetPositionHistoryItem;
import de.spricom.zaster2.entities.BitgetFuturePositionEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Map;

@Mapper
public interface BitgetFuturePositionMapper extends BitgetMapper {

    @Mapping(target = "createdAt", source = "ctime")
    @Mapping(target = "updatedAt", source = "utime")
    BitgetFuturePositionEntity toEntity(Map<String, String> map);

    /**
     * Maps a position of the v3 (unified account) positions history to the columns used for the old v2 data.
     */
    @Mapping(target = "holdSide", source = "posSide")
    @Mapping(target = "posMode", source = "holdMode")
    @Mapping(target = "openAvgPrice", source = "openPriceAvg")
    @Mapping(target = "closeAvgPrice", source = "closePriceAvg")
    @Mapping(target = "pnl", source = "cumRealisedPnl")
    @Mapping(target = "openFee", source = "openFeeTotal")
    @Mapping(target = "closeFee", source = "closeFeeTotal")
    @Mapping(target = "createdAt", source = "createdTime")
    @Mapping(target = "updatedAt", source = "updatedTime")
    BitgetFuturePositionEntity toEntity(BitgetPositionHistoryItem item);
}
