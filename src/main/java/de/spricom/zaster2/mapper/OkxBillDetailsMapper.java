package de.spricom.zaster2.mapper;

import de.spricom.botlib.api.common.mapper.CommonMapper;
import de.spricom.botlib.api.okx.model.BillDetailsData;
import de.spricom.zaster2.entities.OkxBillDetailsEntity;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper
public interface OkxBillDetailsMapper extends CommonMapper {

    OkxBillDetailsEntity toEntity(BillDetailsData bill);

    List<OkxBillDetailsEntity> toEntities(List<BillDetailsData> bills);
}
