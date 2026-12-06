package de.spricom.zaster2.mapper;

import de.spricom.botlib.api.bitget.model.BitgetTaxRecordsItem;
import de.spricom.zaster2.entities.BitgetTaxRecordEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface BitgetTaxRecordMapper extends BitgetMapper {

    @Mapping(target = "bizType", source = "bizType")
    BitgetTaxRecordEntity toEntity(BitgetTaxRecordsItem item, String bizType);
}
