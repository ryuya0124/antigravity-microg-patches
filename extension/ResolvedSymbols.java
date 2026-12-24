package app.antigravitypatch;

/** パッチ適用時に各メソッドの本体を対象 APK の二進名またはメンバー名に置き換える。 */
public final class ResolvedSymbols {
    private ResolvedSymbols() {}

    public static String taskClass() { throw new IllegalStateException(); }
    public static String taskSuccessMethod() { throw new IllegalStateException(); }
    public static String taskFailureMethod() { throw new IllegalStateException(); }
    public static String statusClass() { throw new IllegalStateException(); }
    public static String statusDetailClass() { throw new IllegalStateException(); }
    public static String recoverableExceptionClass() { throw new IllegalStateException(); }
    public static String authExceptionClass() { throw new IllegalStateException(); }

    public static String googleAccountClass() { throw new IllegalStateException(); }
    public static String accountsResponseClass() { throw new IllegalStateException(); }
    public static String tokenMetadataClass() { throw new IllegalStateException(); }
    public static String tokenResponseClass() { throw new IllegalStateException(); }
    public static String accountNameField() { throw new IllegalStateException(); }
    public static String accountTypeField() { throw new IllegalStateException(); }
    public static String includeRestrictedField() { throw new IllegalStateException(); }
    public static String tokenAccountField() { throw new IllegalStateException(); }
    public static String accountIdField() { throw new IllegalStateException(); }
    public static String oauthScopesField() { throw new IllegalStateException(); }
    public static String webLoginUrlsField() { throw new IllegalStateException(); }
    public static String clientScopesField() { throw new IllegalStateException(); }
    public static String tokenIdsField() { throw new IllegalStateException(); }
    public static String delegationTypeField() { throw new IllegalStateException(); }
    public static String delegateeIdField() { throw new IllegalStateException(); }
    public static String handleNotificationField() { throw new IllegalStateException(); }
    public static String expirationField() { throw new IllegalStateException(); }
    public static String grantedScopesField() { throw new IllegalStateException(); }

    public static String schedulerField() { throw new IllegalStateException(); }
    public static String executorField() { throw new IllegalStateException(); }
    public static String startMethod() { throw new IllegalStateException(); }
    public static String configField() { throw new IllegalStateException(); }
    public static String stateField() { throw new IllegalStateException(); }
    public static String idleClass() { throw new IllegalStateException(); }
    public static String idleField() { throw new IllegalStateException(); }
    public static String unitClass() { throw new IllegalStateException(); }
    public static String unitField() { throw new IllegalStateException(); }
    public static String runMethod() { throw new IllegalStateException(); }
    public static String functionClass() { throw new IllegalStateException(); }
    public static String continuationClass() { throw new IllegalStateException(); }
}
