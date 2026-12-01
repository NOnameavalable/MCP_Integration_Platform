package csc207.mcp.interface_adapter.search_market;

import java.util.List;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * JavaFX-observable presentation state dedicated to marketplace search results.
 */
public final class SearchMarketViewModel {
    private final ReadOnlyObjectWrapper<Result> state = new ReadOnlyObjectWrapper<>(
            this, "state", new Result(false, "", List.of(), ""));

    /**
     * Returns the read-only property exposing search result snapshots.
     *
     * <p>Views may observe or bind to this property without being able to overwrite it.
     *
     * @return the read-only search result property
     */
    public ReadOnlyObjectProperty<Result> stateProperty() {
        return state.getReadOnlyProperty();
    }

    /**
     * Returns the latest search result snapshot.
     *
     * @return the current {@link Result}
     */
    public Result getState() {
        return state.get();
    }

    /**
     * Returns whether the most recent search succeeded.
     *
     * @return {@code true} on success
     */
    public boolean isSuccessful() {
        return getState().isSuccessful();
    }

    /**
     * Returns the search keyword associated with the latest successful query.
     *
     * @return the search keyword, or an empty string on failure or initial state
     */
    public String getKeyword() {
        return getState().getKeyword();
    }

    /**
     * Returns the unmodifiable list of matching MCP server names from the latest search.
     *
     * @return matching names in display order
     */
    public List<String> getMatchedNames() {
        return getState().getMatchedNames();
    }

    /**
     * Returns the error message from the most recent failed search attempt.
     *
     * @return the error message, or an empty string on success
     */
    public String getErrorMessage() {
        return getState().getErrorMessage();
    }

    // Presenter invokes these on the JavaFX application thread in the running UI.
    void showSuccess(String keyword, List<String> matchedNames) {
        state.set(new Result(true, keyword, matchedNames, ""));
    }

    void showFailure(String errorMessage) {
        state.set(new Result(false, "", List.of(), errorMessage));
    }

    /**
     * Immutable snapshot of a marketplace search attempt so each completion emits one atomic
     * update.
     */
    public static final class Result {
        private final boolean successful;
        private final String keyword;
        private final List<String> matchedNames;
        private final String errorMessage;

        private Result(boolean successful, String keyword, List<String> matchedNames,
                String errorMessage) {
            this.successful = successful;
            this.keyword = keyword;
            this.matchedNames = List.copyOf(matchedNames);
            this.errorMessage = errorMessage;
        }

        /**
         * Returns whether this search attempt succeeded.
         *
         * @return {@code true} on success
         */
        public boolean isSuccessful() {
            return successful;
        }

        /**
         * Returns the keyword that produced these results.
         *
         * @return the search keyword, or an empty string on failure
         */
        public String getKeyword() {
            return keyword;
        }

        /**
         * Returns the unmodifiable list of matching MCP server names.
         *
         * @return matching names in display order
         */
        public List<String> getMatchedNames() {
            return matchedNames;
        }

        /**
         * Returns the error message for a failed search attempt.
         *
         * @return the error message, or an empty string on success
         */
        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
