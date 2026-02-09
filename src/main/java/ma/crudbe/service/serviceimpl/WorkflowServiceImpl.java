package ma.crudbe.service.serviceimpl;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.crudbe.domain.Order;
import ma.crudbe.repository.OrderRepository;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.runtime.ProcessInstance;
import org.camunda.bpm.engine.task.Task;
import org.springframework.stereotype.Service;
import ma.crudbe.service.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkflowServiceImpl implements WorkflowService {

    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final OrderRepository orderRepository;

    private static final String PROCESS_KEY = "OrderProcess";

    @Override
    public String startOrderProcess(Long orderId) {
        log.info("Starting workflow for order ID: {}", orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found with ID: " + orderId));

        Map<String, Object> variables = new HashMap<>();
        variables.put("orderId", order.getId());
        variables.put("orderNumber", order.getOrderNumber());
        variables.put("customerId", order.getCustomer().getId());
        variables.put("customerEmail", order.getCustomer().getEmail());
        variables.put("totalAmount", order.getFinalAmount());
        variables.put("orderStatus", order.getStatus().name());

        try {
            ProcessInstance processInstance = runtimeService
                    .startProcessInstanceByKey(PROCESS_KEY, order.getOrderNumber(), variables);

            log.info("Started process instance: {} for order: {}",
                    processInstance.getId(), order.getOrderNumber());

            return processInstance.getId();
        } catch (Exception e) {
            log.error("Failed to start process for order: {}", orderId, e);
            throw new RuntimeException("Failed to start workflow", e);
        }
    }

    @Override
    public void completeTask(String taskId, Map<String, Object> variables) {
        log.info("Completing task: {}", taskId);

        try {
            if (variables == null) {
                variables = new HashMap<>();
            }
            taskService.complete(taskId, variables);
            log.info("Task completed successfully: {}", taskId);
        } catch (Exception e) {
            log.error("Failed to complete task: {}", taskId, e);
            throw new RuntimeException("Failed to complete task", e);
        }
    }

    @Override
    public List<Task> getTasksForOrder(Long orderId) {
        log.debug("Fetching tasks for order: {}", orderId);
        return taskService.createTaskQuery()
                .processVariableValueEquals("orderId", orderId)
                .list();
    }

    @Override
    public List<Task> getAllActiveTasks() {
        log.debug("Fetching all active tasks");
        return taskService.createTaskQuery()
                .processDefinitionKey(PROCESS_KEY)
                .active()
                .list();
    }

    @Override
    public List<Task> getTasksForUser(String userId) {
        log.debug("Fetching tasks for user: {}", userId);
        return taskService.createTaskQuery()
                .processDefinitionKey(PROCESS_KEY)
                .taskAssignee(userId)
                .list();
    }

    @Override
    public void claimTask(String taskId, String userId) {
        log.info("User {} claiming task: {}", userId, taskId);

        try {
            taskService.claim(taskId, userId);
            log.info("Task claimed successfully: {} by user: {}", taskId, userId);
        } catch (Exception e) {
            log.error("Failed to claim task: {} by user: {}", taskId, userId, e);
            throw new RuntimeException("Failed to claim task", e);
        }
    }

    @Override
    public void cancelProcess(String processInstanceId) {
        log.info("Cancelling process instance: {}", processInstanceId);

        try {
            runtimeService.deleteProcessInstance(
                    processInstanceId,
                    "Order cancelled by user");
            log.info("Process instance cancelled: {}", processInstanceId);
        } catch (Exception e) {
            log.error("Failed to cancel process: {}", processInstanceId, e);
            throw new RuntimeException("Failed to cancel process", e);
        }
    }

    @Override
    public Map<String, Object> getProcessVariables(String processInstanceId) {
        log.debug("Fetching variables for process: {}", processInstanceId);

        try {
            return runtimeService.getVariables(processInstanceId);
        } catch (Exception e) {
            log.error("Failed to get process variables: {}", processInstanceId, e);
            throw new RuntimeException("Failed to get process variables", e);
        }
    }

    @Override
    public void setProcessVariables(String processInstanceId, Map<String, Object> variables) {
        log.info("Setting variables for process: {}", processInstanceId);

        try {
            runtimeService.setVariables(processInstanceId, variables);
            log.info("Variables set successfully for process: {}", processInstanceId);
        } catch (Exception e) {
            log.error("Failed to set process variables: {}", processInstanceId, e);
            throw new RuntimeException("Failed to set process variables", e);
        }
    }

    @Override
    public ProcessInstance getProcessInstanceByOrderId(Long orderId) {
        log.debug("Fetching process instance for order: {}", orderId);

        return runtimeService.createProcessInstanceQuery()
                .processDefinitionKey(PROCESS_KEY)
                .variableValueEquals("orderId", orderId)
                .singleResult();
    }

    @Override
    public boolean isProcessActive(String processInstanceId) {
        log.debug("Checking if process is active: {}", processInstanceId);

        try {
            ProcessInstance processInstance = runtimeService.createProcessInstanceQuery()
                    .processInstanceId(processInstanceId)
                    .active()
                    .singleResult();

            return processInstance != null;
        } catch (Exception e) {
            log.error("Failed to check process status: {}", processInstanceId, e);
            return false;
        }
    }
}
