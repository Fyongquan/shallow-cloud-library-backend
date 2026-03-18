package com.fyq.shallowcloudlibrarybackend.service.ai;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.rag.DashScopeDocumentRetriever;
import com.alibaba.cloud.ai.dashscope.rag.DashScopeDocumentRetrieverOptions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.retrieval.search.DocumentRetriever;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * CS 客服知识库检索服务（RAG）。
 */
@Slf4j
@Component
@ConditionalOnClass(name = {
        "com.alibaba.cloud.ai.dashscope.api.DashScopeApi",
        "org.springframework.ai.rag.Query"
})
public class CsKnowledgeRagService {

    @Value("${aliYunAi.apiKey:}")
    private String apiKey;

    @Value("${aliYunAi.ragName:}")
    private String ragName;

    @Value("${aliYunAi.ragTopK:4}")
    private Integer ragTopK;

    @Value("${aliYunAi.ragMaxDocs:4}")
    private Integer ragMaxDocs;

    @Value("${aliYunAi.ragChunkMaxChars:600}")
    private Integer ragChunkMaxChars;

    private volatile DocumentRetriever documentRetriever;

    public String retrieveContext(String question) {
        if (StrUtil.isBlank(question) || StrUtil.isBlank(ragName) || StrUtil.isBlank(apiKey)) {
            return "";
        }
        try {
            List<Document> documents = getDocumentRetriever().retrieve(new Query(question));
            if (CollUtil.isEmpty(documents)) {
                return "";
            }

            StringBuilder contextBuilder = new StringBuilder();
            int maxDocs = getSafePositive(ragMaxDocs, 4);
            int maxChars = getSafePositive(ragChunkMaxChars, 600);
            int index = 0;
            for (Document document : documents) {
                if (document == null || StrUtil.isBlank(document.getText())) {
                    continue;
                }
                if (index >= maxDocs) {
                    break;
                }
                index++;
                contextBuilder.append("[").append(index).append("] ")
                        .append(truncate(document.getText(), maxChars))
                        .append("\n");
            }
            return StrUtil.trim(contextBuilder.toString());
        } catch (Exception e) {
            log.warn("cs rag retrieve failed, ragName={}, reason={}", ragName, e.getMessage());
            return "";
        }
    }

    private DocumentRetriever getDocumentRetriever() {
        if (documentRetriever != null) {
            return documentRetriever;
        }
        synchronized (this) {
            if (documentRetriever == null) {
                DashScopeApi dashScopeApi = DashScopeApi.builder()
                        .apiKey(apiKey)
                        .build();
                DashScopeDocumentRetrieverOptions options = DashScopeDocumentRetrieverOptions.builder()
                        .withIndexName(ragName)
                        .withDenseSimilarityTopK(getSafePositive(ragTopK, 4))
                        .build();
                documentRetriever = new DashScopeDocumentRetriever(dashScopeApi, options);
            }
        }
        return documentRetriever;
    }

    private static int getSafePositive(Integer value, int defaultValue) {
        if (value == null || value <= 0) {
            return defaultValue;
        }
        return value;
    }

    private static String truncate(String text, int maxChars) {
        String safeText = StrUtil.trim(text);
        if (safeText.length() <= maxChars) {
            return safeText;
        }
        return safeText.substring(0, maxChars) + "...";
    }
}
