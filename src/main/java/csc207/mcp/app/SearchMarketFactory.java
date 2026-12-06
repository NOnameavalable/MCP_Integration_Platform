package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.search.CommonsTextNameScorer;
import csc207.mcp.interface_adapter.search_market.SearchMarketController;
import csc207.mcp.interface_adapter.search_market.SearchMarketPresenter;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import csc207.mcp.use_case.search_market.SearchMarketInteractor;
import java.util.function.Consumer;

/** Assembles name scoring and search presentation for a loaded marketplace catalog. */
public final class SearchMarketFactory {
  private SearchMarketFactory() {}

  /** Creates a search controller whose presenter updates {@code viewModel} on the JavaFX thread. */
  public static SearchMarketController create(SearchMarketViewModel viewModel) {
    return assemble(new SearchMarketPresenter(viewModel));
  }

  /** For tests or an application-provided UI dispatcher. */
  public static SearchMarketController create(SearchMarketViewModel viewModel,
                        Consumer<Runnable> uiDispatcher) {
    return assemble(new SearchMarketPresenter(viewModel, uiDispatcher));
  }

  private static SearchMarketController assemble(SearchMarketPresenter presenter) {
    SearchMarketInteractor interactor =
        new SearchMarketInteractor(presenter, new CommonsTextNameScorer());
    return new SearchMarketController(interactor);
  }
}
