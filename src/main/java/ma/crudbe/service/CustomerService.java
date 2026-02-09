package ma.crudbe.service;


import ma.crudbe.dto.CustomerDTO;
import ma.crudbe.emu.CustomerStatus;

import java.util.List;

public interface CustomerService {

    /**
     * Create a new customer
     */
    CustomerDTO createCustomer(CustomerDTO customerDTO);

    /**
     * Get customer by ID
     */
    CustomerDTO getCustomerById(Long id);

    /**
     * Get customer by email
     */
    CustomerDTO getCustomerByEmail(String email);

    /**
     * Get all customers
     */
    List<CustomerDTO> getAllCustomers();

    /**
     * Get customers by status
     */
    List<CustomerDTO> getCustomersByStatus(CustomerStatus status);

    /**
     * Update customer
     */
    CustomerDTO updateCustomer(Long id, CustomerDTO customerDTO);

    /**
     * Update customer status
     */
    void updateCustomerStatus(Long id, CustomerStatus status);

    /**
     * Delete customer
     */
    void deleteCustomer(Long id);

    /**
     * Check if email exists
     */
    boolean existsByEmail(String email);

    /**
     * Get customer with orders
     */
    CustomerDTO getCustomerWithOrders(Long id);
}
