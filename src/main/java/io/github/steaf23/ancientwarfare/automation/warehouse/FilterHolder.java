package io.github.steaf23.ancientwarfare.automation.warehouse;

/** Has filters that players can change. */
public interface FilterHolder {

	Filters getFilters();

	void onFiltersChanged();
}
