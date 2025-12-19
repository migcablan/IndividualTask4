package dacd.cabeza;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.LogAxis;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.File;

public class PlotJavaResults {

	private static class JavaRow {
		int N;
		double naiveMs;
		double blockedMs;
		double distMs;
	}

	public static void main(String[] args) throws Exception {
		JavaRow[] javaRows = readJavaCsv("results_java_hazelcast.csv");

		plotJavaTimes(javaRows, "java_times_vs_N.png");
		plotSpeedupDistributed(javaRows, "java_speedup_distributed.png");
		plotBarN2048(javaRows, "java_n2048_bars.png");
	}


	private static JavaRow[] readJavaCsv(String path) throws IOException {
		try (BufferedReader br = new BufferedReader(new FileReader(path))) {
			br.readLine(); // cabecera
			return br.lines()
					.map(PlotJavaResults::parseJavaRow)
					.toArray(JavaRow[]::new);
		}
	}

	private static JavaRow parseJavaRow(String line) {
		String[] parts = line.split(",");
		JavaRow r = new JavaRow();
		r.N = Integer.parseInt(parts[0].trim());
		// N,blockSize,naiveMs,blockedMs,distributedMs,...
		r.naiveMs   = Double.parseDouble(parts[2].trim());
		r.blockedMs = Double.parseDouble(parts[3].trim());
		r.distMs    = Double.parseDouble(parts[4].trim());
		return r;
	}


	private static void plotJavaTimes(JavaRow[] rows, String outFile) throws IOException {
		XYSeries naive   = new XYSeries("Naive");
		XYSeries blocked = new XYSeries("Blocked");
		XYSeries dist    = new XYSeries("Distributed");

		for (JavaRow r : rows) {
			naive.add(r.N,   r.naiveMs);
			blocked.add(r.N, r.blockedMs);
			dist.add(r.N,    r.distMs);
		}

		XYSeriesCollection dataset = new XYSeriesCollection();
		dataset.addSeries(naive);
		dataset.addSeries(blocked);
		dataset.addSeries(dist);

		JFreeChart chart = ChartFactory.createXYLineChart(
				"Java: Tiempo vs tamaño de matriz",
				"N",
				"Tiempo (ms)",
				dataset,
				PlotOrientation.VERTICAL,
				true,
				true,
				false
		);

		XYPlot plot = chart.getXYPlot();
		LogAxis logAxis = new LogAxis("Tiempo (ms, log)");
		plot.setRangeAxis(logAxis);

		ChartUtils.saveChartAsPNG(new File(outFile), chart, 900, 600);
	}


	private static void plotSpeedupDistributed(JavaRow[] rows, String outFile) throws IOException {
		XYSeries speedup = new XYSeries("Speedup distributed (naive / distributed)");

		for (JavaRow r : rows) {
			if (r.distMs > 0) {
				double s = r.naiveMs / r.distMs;
				speedup.add(r.N, s);
			}
		}

		XYSeriesCollection dataset = new XYSeriesCollection();
		dataset.addSeries(speedup);

		JFreeChart chart = ChartFactory.createXYLineChart(
				"Java: Speedup distribuido vs tamaño",
				"N",
				"Speedup",
				dataset,
				PlotOrientation.VERTICAL,
				true,
				true,
				false
		);

		ChartUtils.saveChartAsPNG(new File(outFile), chart, 900, 600);
	}


	private static void plotBarN2048(JavaRow[] rows, String outFile) throws IOException {
		DefaultCategoryDataset dataset = new DefaultCategoryDataset();

		JavaRow r2048 = null;
		for (JavaRow r : rows) {
			if (r.N == 2048) {
				r2048 = r;
				break;
			}
		}

		if (r2048 != null) {
			dataset.addValue(r2048.naiveMs,   "Naive",       "Java N=2048");
			dataset.addValue(r2048.blockedMs, "Blocked",     "Java N=2048");
			dataset.addValue(r2048.distMs,    "Distributed", "Java N=2048");
		}

		JFreeChart chart = ChartFactory.createBarChart(
				"Java: tiempos para N=2048",
				"Versión",
				"Tiempo (ms)",
				dataset,
				PlotOrientation.VERTICAL,
				true,
				true,
				false
		);

		CategoryPlot plot = chart.getCategoryPlot();
		LogAxis logAxis = new LogAxis("Tiempo (ms, log)");
		plot.setRangeAxis(logAxis);

		ChartUtils.saveChartAsPNG(new File(outFile), chart, 800, 600);
	}
}
