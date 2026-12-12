package de.spricom.zaster2.mapper;

import de.spricom.botlib.api.common.mapper.CommonMapper;
import de.spricom.botlib.api.okx.model.OkxPositionHistoryItem;
import de.spricom.zaster2.entities.OkxFuturePositionEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface OkxFuturePositionMapper extends CommonMapper {

    @Mapping(target = "createdAt", source = "CTime")
    @Mapping(target = "updatedAt", source = "UTime")
    OkxFuturePositionEntity toEntity(OkxPositionHistoryItem item);
}
