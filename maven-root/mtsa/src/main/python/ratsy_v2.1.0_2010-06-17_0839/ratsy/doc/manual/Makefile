.PHONY: run full qiock tidy clean

all: full

###############  specify below variables ##################

# this is the name of the main tex file (without extention) 
rat_file=RatsyManual

full: rat $(rat_file).ps $(rat_file).pdf

$(rat_file).ps: run
	dvips -o $(rat_file).ps $(rat_file).dvi

$(rat_file).pdf: run
	ps2pdf $(rat_file).ps $(rat_file).pdf


# RAT COMPILATION
rat:
	@{ latex $(rat_file) \
  && bibtex $(rat_file) \
  && latex $(rat_file) \
  &&echo makeindex $(rat_file) \
  && echo -e "\n------------------------------------------------------" \
  && echo    "             THE LAST COMPILATION                      " \
  && echo -e "------------------------------------------------------\n" \
  && latex $(rat_file); }


#################################
tidy:
	rm -f *~ *.aux *.lof *.log *.lot *.toc *.bbl *.blg 
	rm -f *.bak *.idx *.ilg *.ind *.pgm *.adx *.ndx

clean: tidy
	rm -f *.dvi

veryclean: clean
	rm -f *.ps *.pdf

