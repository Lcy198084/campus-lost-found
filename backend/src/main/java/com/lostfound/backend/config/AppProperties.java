package com.lostfound.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Jwt jwt = new Jwt();
    private final Ai ai = new Ai();
    private final Match match = new Match();
    private final Upload upload = new Upload();
    private final Status status = new Status();
    private final Cors cors = new Cors();

    public Jwt getJwt() {
        return jwt;
    }

    public Ai getAi() {
        return ai;
    }

    public Match getMatch() {
        return match;
    }

    public Upload getUpload() {
        return upload;
    }

    public Status getStatus() {
        return status;
    }

    public Cors getCors() {
        return cors;
    }

    public static class Cors {
        private java.util.List<String> allowedOrigins = new java.util.ArrayList<>(java.util.List.of(
                "http://localhost:5173", "http://127.0.0.1:5173"));

        public java.util.List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(java.util.List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class Status {
        private String modelDir = "../ai-service/models/qwen2.5-1.5b-instruct";
        private long expectedModelBytes = 3090000000L;
        private String progressFile = "../docs/progress.json";

        public String getModelDir() {
            return modelDir;
        }

        public void setModelDir(String modelDir) {
            this.modelDir = modelDir;
        }

        public long getExpectedModelBytes() {
            return expectedModelBytes;
        }

        public void setExpectedModelBytes(long expectedModelBytes) {
            this.expectedModelBytes = expectedModelBytes;
        }

        public String getProgressFile() {
            return progressFile;
        }

        public void setProgressFile(String progressFile) {
            this.progressFile = progressFile;
        }
    }

    public static class Upload {
        private String dir = "uploads";

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }
    }

    public static class Jwt {
        private String secret;
        private int expireHours = 72;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public int getExpireHours() {
            return expireHours;
        }

        public void setExpireHours(int expireHours) {
            this.expireHours = expireHours;
        }
    }

    public static class Ai {
        private String baseUrl = "http://127.0.0.1:5000";

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }
    }

    public static class Match {
        private int topK = 10;
        private double minScore = 30;
        private double notifyScore = 60;
        private int notifyLimit = 3;
        private int rematchLimit = 200;

        public int getTopK() {
            return topK;
        }

        public void setTopK(int topK) {
            this.topK = topK;
        }

        public double getMinScore() {
            return minScore;
        }

        public void setMinScore(double minScore) {
            this.minScore = minScore;
        }

        public double getNotifyScore() {
            return notifyScore;
        }

        public void setNotifyScore(double notifyScore) {
            this.notifyScore = notifyScore;
        }

        public int getNotifyLimit() {
            return notifyLimit;
        }

        public void setNotifyLimit(int notifyLimit) {
            this.notifyLimit = notifyLimit;
        }

        public int getRematchLimit() {
            return rematchLimit;
        }

        public void setRematchLimit(int rematchLimit) {
            this.rematchLimit = rematchLimit;
        }
    }
}
