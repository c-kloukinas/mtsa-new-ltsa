import csv
import pandas
import glob

def leer_tabla(path):
	df_con_corte = pandas.DataFrame(columns=["Name", "TotalTime", "IterationCount", "TotalRefinements", "LastRefinementIteration", 
		"LastRefinementTime", "TotalResets", "LastResetIteration", "LastResetTime", "Coverages"])
	for filepath in glob.iglob(path):
		df = pandas.read_csv(filepath, names=["Name", "TotalTime", "IterationCount", "TotalRefinements", "LastRefinementIteration", 
			"LastRefinementTime", "TotalResets", "LastResetIteration", "LastResetTime", "Coverages"])
		df = df.iloc[1:]
		df_con_corte = df_con_corte.append(df, ignore_index=True)
	df_con_corte.sort_values(by=["Name"], inplace=True)
	return df_con_corte

def leer_tablas():
	df_con_corte = leer_tabla("ResultsConCorte/*.csv")
	df_col = leer_tabla("ResultsColaborativoConCorte/*.csv")
	df_no_col = leer_tabla("ResultsNoColaborativo/*.csv")

	return df_con_corte, df_col, df_no_col


def escribir_tabla_unificada(filename, dataframe):
	with open(filename, mode='w') as csv_file:
		dataframe.to_csv(filename)


def escribir_tablas_unificadas(df, df_col, df_no_col):
	escribir_tabla_unificada("tablaResultadosConCorte.csv", df)
	escribir_tabla_unificada("tablaResultadosColaborativoConCorte.csv", df_col)
	escribir_tabla_unificada("tablaResultadosNoColaborativoConCorte.csv", df_no_col)

if __name__ == '__main__':
	df, df_col, df_no_col = leer_tablas()
	escribir_tablas_unificadas(df, df_col, df_no_col)