import csv
import pandas
import glob
import re
from ast import literal_eval
def leer_tabla(path):
	print(path)
	df_con_corte = pandas.DataFrame(columns=["Name", "TotalTime", "IterationCount", "TotalRefinements", "LastRefinementIteration", 
		"LastRefinementTime", "TotalResets", "LastResetIteration", "LastResetTime", "Coverages","Cut"])
	for filepath in glob.iglob(path):
		#Estoy dentro de un caso de estudio
		df = pandas.read_csv(filepath)
		#Aca faltaria recuperar el nombre
		coverages = df["Coverages"]
		nombre = df["Name"].iloc[0]
		corridas = len(coverages)
		promedio_estados_por_maquina = []
		promedio_transiciones_por_maquina = []
		#Coverages tiene todas las corridas de un caso de test
		for coverage in coverages:
			#Coverage es una sola corrida (puede tener varias maquinas)
			print(coverage)
			lista_coberturas = re.findall(r'\(\d+.?\d*,\d+.?\d*\)', coverage)
			indice = 0
			for string_cobertura in lista_coberturas:
				(cobertura_transiciones, cobertura_estados) = literal_eval(string_cobertura)
				try:
					promedio_estados_por_maquina[indice] += cobertura_estados
					promedio_transiciones_por_maquina[indice] += cobertura_transiciones
				except IndexError:
					promedio_estados_por_maquina.append(cobertura_estados)
					promedio_transiciones_por_maquina.append(cobertura_transiciones)
				indice+=1

		#Tengo en cada posicion la suma de todas las coberturas de una maquina
		for i in range(len(promedio_estados_por_maquina)):
			promedio_estados_por_maquina[i] = promedio_estados_por_maquina[i]/corridas
			promedio_transiciones_por_maquina[i] = promedio_transiciones_por_maquina[i]/corridas

		coverages_promedio = []
		for i in range(len(promedio_estados_por_maquina)):
			coverages_promedio.append((promedio_transiciones_por_maquina[i], promedio_estados_por_maquina[i]))
		print("Promedios")
		print(coverages_promedio)
		#Podria haber problemas al reemplazar en la string pero no creo que pise valores correctos
		un_coverage = coverages.iloc[0]

		nombres_maquinas = re.findall(r'\w+=', coverage)
		print("Nombres maquinas")
		print(nombres_maquinas)
		coverage_nuevo = ["{"]
		indice = 0
		for nombre_maquina in nombres_maquinas:
			coverage_nuevo.append(nombre_maquina)
			coverage_nuevo.append(str(coverages_promedio[indice]))
			coverage_nuevo.append(",")
			indice+=1

		del coverage_nuevo[-1]
		coverage_nuevo.append("}")

		print("Coverage nuevo")
		print(coverage_nuevo)
		df = df.mean(axis=0)
		#Ahora es una sola linea
		df["Name"] = nombre
		df["Coverages"] = "".join(coverage_nuevo)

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
		dataframe.to_csv(filename, index=False)


def escribir_tablas_unificadas(df, df_col, df_no_col):
	escribir_tabla_unificada("tablaResultadosConCorte.csv", df)
	escribir_tabla_unificada("tablaResultadosColaborativoConCorte.csv", df_col)
	escribir_tabla_unificada("tablaResultadosNoColaborativoConCorte.csv", df_no_col)

if __name__ == '__main__':
	df, df_col, df_no_col = leer_tablas()
	escribir_tablas_unificadas(df, df_col, df_no_col)