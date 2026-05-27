package com.flow.trigger.job;

import com.flow.execution.service.WorkflowExecutionService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashMap;
import java.util.UUID;

@DisallowConcurrentExecution
@Slf4j
public class WorkflowCronJob implements Job {

    @Autowired
    private WorkflowExecutionService executionService;

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        String workflowIdStr = context.getMergedJobDataMap().getString("workflowId");
        if (workflowIdStr == null) {
            log.error("WorkflowCronJob: missing workflowId in job data");
            return;
        }

        UUID workflowId = UUID.fromString(workflowIdStr);
        log.info("Cron trigger fired for workflow: {}", workflowId);

        try {
            executionService.executeWorkflow(workflowId, new HashMap<>(), "CRON");
        } catch (Exception e) {
            log.error("Failed to trigger workflow {} from cron: {}", workflowId, e.getMessage(), e);
            throw new JobExecutionException(e, false);
        }
    }
}
