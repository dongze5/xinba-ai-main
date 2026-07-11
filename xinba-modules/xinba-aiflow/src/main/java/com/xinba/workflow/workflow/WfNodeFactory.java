package com.xinba.workflow.workflow;

import com.xinba.workflow.entity.WorkflowComponent;
import com.xinba.workflow.entity.WorkflowNode;
import com.xinba.workflow.workflow.node.AbstractWfNode;
import com.xinba.workflow.workflow.node.EndNode;
import com.xinba.workflow.workflow.node.humanFeedBack.HumanFeedbackNode;
import com.xinba.workflow.workflow.node.answer.LLMAnswerNode;
import com.xinba.workflow.workflow.node.httpRequest.HttpRequestNode;
import com.xinba.workflow.workflow.node.image.ImageNode;
import com.xinba.workflow.workflow.node.keywordExtractor.KeywordExtractorNode;
import com.xinba.workflow.workflow.node.knowledgeRetrieval.KnowledgeRetrievalNode;
import com.xinba.workflow.workflow.node.mailSend.MailSendNode;
import com.xinba.workflow.workflow.node.start.StartNode;
import com.xinba.workflow.workflow.node.switcher.SwitcherNode;

public class WfNodeFactory {
    public static AbstractWfNode create(WorkflowComponent wfComponent, WorkflowNode nodeDefinition,
                                        WfState wfState, WfNodeState nodeState) {
        AbstractWfNode wfNode = null;
        switch (WfComponentNameEnum.getByName(wfComponent.getName())) {
            case START -> wfNode = new StartNode(wfComponent, nodeDefinition, wfState, nodeState);
            case LLM_ANSWER -> wfNode = new LLMAnswerNode(wfComponent, nodeDefinition, wfState, nodeState);
            case KEYWORD_EXTRACTOR -> wfNode = new KeywordExtractorNode(wfComponent, nodeDefinition, wfState, nodeState);
            case TONGYI_WANX -> wfNode = new ImageNode(wfComponent, nodeDefinition, wfState, nodeState);
            case KNOWLEDGE_RETRIEVER -> wfNode = new KnowledgeRetrievalNode(wfComponent, nodeDefinition, wfState, nodeState);
            case END -> wfNode = new EndNode(wfComponent, nodeDefinition, wfState, nodeState);
            case MAIL_SEND -> wfNode = new MailSendNode(wfComponent, nodeDefinition, wfState, nodeState);
            case HTTP_REQUEST -> wfNode = new HttpRequestNode(wfComponent, nodeDefinition, wfState, nodeState);
            case SWITCHER -> wfNode = new SwitcherNode(wfComponent, nodeDefinition, wfState, nodeState);
            case HUMAN_FEEDBACK -> wfNode = new HumanFeedbackNode(wfComponent, nodeDefinition, wfState, nodeState);
            default -> {
            }
        }
        return wfNode;
    }
}
