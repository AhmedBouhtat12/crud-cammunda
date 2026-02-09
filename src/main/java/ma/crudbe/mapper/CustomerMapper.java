package ma.crudbe.mapper;


import ma.crudbe.domain.Customer;
import ma.crudbe.dto.CustomerDTO;
import org.springframework.web.bind.annotation.Mapping;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = {OrderMapper.class})
public interface CustomerMapper {

    @Mapping(target = "orders", ignore = true)
    CustomerDTO toDTO(Customer customer);

    CustomerDTO toDTOWithOrders(Customer customer);

    @Mapping(target = "orders", ignore = true)
    Customer toEntity(CustomerDTO customerDTO);
}
