package com.mpraviap.provider_service.application.mapper;

import com.mpraviap.provider_service.application.dto.ProviderRequestDto;
import com.mpraviap.provider_service.application.dto.ProviderResponseDto;
import com.mpraviap.provider_service.domain.model.Provider;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface ProviderServiceMapper {

    @Mapping(target = "createdAt", expression = "java(java.time.LocalDateTime.now())")
    Provider toProvider(ProviderRequestDto userRequestDto);

    ProviderResponseDto toProviderResponseDto(Provider provider);

    Provider toProvider(@MappingTarget Provider customer, ProviderRequestDto userRequestDto);
}
