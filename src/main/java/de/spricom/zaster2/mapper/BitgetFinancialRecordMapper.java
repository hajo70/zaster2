package de.spricom.zaster2.mapper;

import de.spricom.botlib.api.bitget.model.BitgetFinancialRecordsItem;
import de.spricom.botlib.api.common.mapper.CommonMapper;
import de.spricom.zaster2.entities.BitgetFinancialRecordEntity;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper
public interface BitgetFinancialRecordMapper extends CommonMapper {

    BitgetFinancialRecordEntity toEntity(BitgetFinancialRecordsItem item);

    List<BitgetFinancialRecordEntity> toEntities(List<BitgetFinancialRecordsItem> items);
}
