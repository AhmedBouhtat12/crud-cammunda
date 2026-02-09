package ma.crudbe.service;


import org.camunda.bpm.engine.runtime.ProcessInstance;
import org.camunda.bpm.engine.task.Task;

import java.util.List;
import java.util.Map;

public interface WorkflowService {

    /**
     * Start order process
     */
    String startOrderProcess(Long orderId);

    /**
     * Complete a task
     */
    void completeTask(String taskId, Map<String, Object> variables);

    /**
     * Get tasks for order
     */
    List<Task> getTasksForOrder(Long orderId);

    /**
     * Get all active tasks
     */
    List<Task> getAllActiveTasks();

    /**
     * Get tasks assigned to user
     */
    List<Task> getTasksForUser(String userId);

    /**
     * Claim task
     */
    void claimTask(String taskId, String userId);

    /**
     * Cancel process
     */
    void cancelProcess(String processInstanceId);

    /**
     * Get process variables
     */
    Map<String, Object> getProcessVariables(String processInstanceId);

    /**
     * Set process variables
     */
    void setProcessVariables(String processInstanceId, Map<String, Object> variables);

    /**
     * Get process instance by order ID
     */
    ProcessInstance getProcessInstanceByOrderId(Long orderId);

    /**
     * Check if process is active
     */
    boolean isProcessActive(String processInstanceId);
}
