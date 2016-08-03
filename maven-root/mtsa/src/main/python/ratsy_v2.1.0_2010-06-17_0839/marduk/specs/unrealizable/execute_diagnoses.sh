#!/bin/bash

cd ../../src/

#----------------------------------------------------------------------------------------------------
#                                         GENBUF_5 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_5_woef_a.xml
#----------------------------------

echo computing single fault diagnoses for genbuf_5_woef_a.xml ...
echo ================computing single fault diagnoses for genbuf_5_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_5_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_5_woef_a_sf.txt


# echo computing all diagnoses for genbuf_5_woef_a.xml ...
# echo ================computing all diagnoses for genbuf_5_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_woef_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_5_woef_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_5_woef_a.txt

#---------------------------------
# testing with genbuf_5_wsf_a.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_5_wsf_a.xml ...
echo ================computing single fault diagnoses for genbuf_5_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_5_wsf_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_5_wsf_a_sf.txt

# echo computing all diagnoses for genbuf_5_wsf_a.xml ...
# echo ================computing all diagnoses for genbuf_5_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wsf_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_5_wsf_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_5_wsf_a.txt

#---------------------------------
# testing with genbuf_5_wsf_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_5_wsf_b.xml ...
echo ================computing single fault diagnoses for genbuf_5_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_5_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_5_wsf_b_sf.txt

# echo computing all diagnoses for genbuf_5_wsf_b.xml ...
# echo ================computing all diagnoses for genbuf_5_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wsf_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_5_wsf_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_5_wsf_b.txt

#---------------------------------
# testing with genbuf_5_wst_a.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_5_wst_a.xml ...
echo ================computing single fault diagnoses for genbuf_5_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_5_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_5_wst_a_sf.txt

# echo computing all diagnoses for genbuf_5_wst_a.xml ...
# echo ================computing all diagnoses for genbuf_5_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wst_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_5_wst_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_5_wst_a.txt

#---------------------------------
# testing with genbuf_5_wst_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_5_wst_b.xml ...
echo ================computing single fault diagnoses for genbuf_5_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_5_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_5_wst_b_sf.txt

# echo computing all diagnoses for genbuf_5_wst_b.xml ...
# echo ================computing all diagnoses for genbuf_5_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wst_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_5_wst_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_5_wst_b.txt


#----------------------------------------------------------------------------------------------------
#                                         AMBA 2 variants
#----------------------------------------------------------------------------------------------------

#-------------------------------
# testing with amba_2_woef_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_2_woef_a.xml ...
echo ================computing single fault diagnoses for amba_2_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_2_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_2_woef_a_sf.txt

# echo computing all diagnoses for amba_2_woef_a.xml ...
# echo ================computing all diagnoses for amba_2_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_woef_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_2_woef_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_2_woef_a.txt

#-------------------------------
# testing with amba_2_wsf_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_2_wsf_a.xml ...
echo ================computing single fault diagnoses for amba_2_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_2_wsf_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_2_wsf_a_sf.txt

# echo computing all diagnoses for amba_2_wsf_a.xml ...
# echo ================computing all diagnoses for amba_2_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wsf_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_2_wsf_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_2_wsf_a.txt

#-------------------------------
# testing with amba_2_wsf_b.xml
#-------------------------------

echo computing single fault diagnoses for amba_2_wsf_b.xml ...
echo ================computing single fault diagnoses for amba_2_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_2_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_2_wsf_b_sf.txt

# echo computing all diagnoses for amba_2_wsf_b.xml ...
# echo ================computing all diagnoses for amba_2_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wsf_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_2_wsf_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_2_wsf_b.txt


#-------------------------------
# testing with amba_2_wst_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_2_wst_a.xml ...
echo ================computing single fault diagnoses for amba_2_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_2_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_2_wst_a_sf.txt

# echo computing all diagnoses for amba_2_wst_a.xml ...
# echo ================computing all diagnoses for amba_2_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wst_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_2_wst_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_2_wst_a.txt

#-------------------------------
# testing with amba_2_wst_b.xml
#-------------------------------

echo computing single fault diagnoses for amba_2_wst_b.xml ...
echo ================computing single fault diagnoses for amba_2_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_2_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_2_wst_b_sf.txt

# echo computing all diagnoses for amba_2_wst_b.xml ...
# echo ================computing all diagnoses for amba_2_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wst_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_2_wst_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_2_wst_b.txt

#----------------------------------------------------------------------------------------------------
#                                         GENBUF_20 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_20_woef_a.xml
#----------------------------------

echo computing single fault diagnoses for genbuf_20_woef_a.xml ...
echo ================computing single fault diagnoses for genbuf_20_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_20_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_20_woef_a_sf.txt

# echo computing all diagnoses for genbuf_20_woef_a.xml ...
# echo ================computing all diagnoses for genbuf_20_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_woef_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_20_woef_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_20_woef_a.txt

#---------------------------------
# testing with genbuf_20_wsf_a.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_20_wsf_a.xml ...
echo ================computing single fault diagnoses for genbuf_20_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_20_wsf_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_20_wsf_a_sf.txt

# echo computing all diagnoses for genbuf_20_wsf_a.xml ...
# echo ================computing all diagnoses for genbuf_20_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wsf_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_20_wsf_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_20_wsf_a.txt

#---------------------------------
# testing with genbuf_20_wsf_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_20_wsf_b.xml ...
echo ================computing single fault diagnoses for genbuf_20_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_20_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_20_wsf_b_sf.txt

# echo computing all diagnoses for genbuf_20_wsf_b.xml ...
# echo ================computing all diagnoses for genbuf_20_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wsf_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_20_wsf_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_20_wsf_b.txt

#---------------------------------
# testing with genbuf_20_wst_a.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_20_wst_a.xml ...
echo ================computing single fault diagnoses for genbuf_20_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_20_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_20_wst_a_sf.txt

# echo computing all diagnoses for genbuf_20_wst_a.xml ...
# echo ================computing all diagnoses for genbuf_20_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wst_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_20_wst_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_20_wst_a.txt

#---------------------------------
# testing with genbuf_20_wst_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_20_wst_b.xml ...
echo ================computing single fault diagnoses for genbuf_20_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_20_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_20_wst_b_sf.txt

# echo computing all diagnoses for genbuf_20_wst_b.xml ...
# echo ================computing all diagnoses for genbuf_20_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wst_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_20_wst_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_20_wst_b.txt


#----------------------------------------------------------------------------------------------------
#                                         AMBA_3 variants
#----------------------------------------------------------------------------------------------------

#-------------------------------
# testing with amba_3_woef_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_3_woef_a.xml ...
echo ================computing single fault diagnoses for amba_3_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_3_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_3_woef_a_sf.txt

# echo computing all diagnoses for amba_3_woef_a.xml ...
# echo ================computing all diagnoses for amba_3_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_woef_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_3_woef_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_3_woef_a.txt

#-------------------------------
# testing with amba_3_wsf_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_3_wsf_a.xml ...
echo ================computing single fault diagnoses for amba_3_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_3_wsf_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_3_wsf_a_sf.txt

# echo computing all diagnoses for amba_3_wsf_a.xml ...
# echo ================computing all diagnoses for amba_3_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wsf_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_3_wsf_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_3_wsf_a.txt

#-------------------------------
# testing with amba_3_wsf_b.xml
#-------------------------------

echo computing single fault diagnoses for amba_3_wsf_b.xml ...
echo ================computing single fault diagnoses for amba_3_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_3_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_3_wsf_b_sf.txt

# echo computing all diagnoses for amba_3_wsf_b.xml ...
# echo ================computing all diagnoses for amba_3_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wsf_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_3_wsf_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_3_wsf_b.txt

#-------------------------------
# testing with amba_3_wst_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_3_wst_a.xml ...
echo ================computing single fault diagnoses for amba_3_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_3_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_3_wst_a_sf.txt

# echo computing all diagnoses for amba_3_wst_a.xml ...
# echo ================computing all diagnoses for amba_3_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wst_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_3_wst_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_3_wst_a.txt

#-------------------------------
# testing with amba_3_wst_b.xml
#-------------------------------

echo computing single fault diagnoses for amba_3_wst_b.xml ...
echo ================computing single fault diagnoses for amba_3_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_3_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_3_wst_b_sf.txt

# echo computing all diagnoses for amba_3_wst_b.xml ...
# echo ================computing all diagnoses for amba_3_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wst_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_3_wst_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_3_wst_b.txt


#----------------------------------------------------------------------------------------------------
#                                         GENBUF_40 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_40_woef_a.xml
#----------------------------------

echo computing single fault diagnoses for genbuf_40_woef_a.xml ...
echo ================computing single fault diagnoses for genbuf_40_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_40_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_40_woef_a_sf.txt

# echo computing all diagnoses for genbuf_40_woef_a.xml ...
# echo ================computing all diagnoses for genbuf_40_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_woef_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_40_woef_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_40_woef_a.txt


#---------------------------------
# testing with genbuf_40_wsf_a.xml
#---------------------------------

# echo computing single fault diagnoses for genbuf_40_wsf_a.xml ...
# echo ================computing single fault diagnoses for genbuf_40_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null

#echo computing all diagnoses for genbuf_40_wsf_a.xml ...
# echo ================computing all diagnoses for genbuf_40_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wsf_a.xml -o ./out0.v --dm Duv 1>/dev/null

#---------------------------------
# testing with genbuf_40_wsf_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_40_wsf_b.xml ...
echo ================computing single fault diagnoses for genbuf_40_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_40_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_40_wsf_b_sf.txt

# echo computing all diagnoses for genbuf_40_wsf_b.xml ...
# echo ================computing all diagnoses for genbuf_40_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wsf_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_40_wsf_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_40_wsf_b.txt


#---------------------------------
# testing with genbuf_40_wst_a.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_40_wst_a.xml ...
echo ================computing single fault diagnoses for genbuf_40_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_40_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_40_wst_a_sf.txt

# echo computing all diagnoses for genbuf_40_wst_a.xml ...
# echo ================computing all diagnoses for genbuf_40_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wst_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_40_wst_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_40_wst_a.txt

#---------------------------------
# testing with genbuf_40_wst_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_40_wst_b.xml ...
echo ================computing single fault diagnoses for genbuf_40_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_40_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_40_wst_b_sf.txt

# echo computing all diagnoses for genbuf_40_wst_b.xml ...
# echo ================computing all diagnoses for genbuf_40_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wst_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_40_wst_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_40_wst_b.txt


#----------------------------------------------------------------------------------------------------
#                                         AMBA_4 variants
#----------------------------------------------------------------------------------------------------

#-------------------------------
# testing with amba_4_woef_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_4_woef_a.xml ...
echo ================computing single fault diagnoses for amba_4_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_4_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_4_woef_a_sf.txt

# echo computing all diagnoses for amba_4_woef_a.xml ...
# echo ================computing all diagnoses for amba_4_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_woef_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_4_woef_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_4_woef_a.txt

#-------------------------------
# testing with amba_4_wsf_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_4_wsf_a.xml ...
echo ================computing single fault diagnoses for amba_4_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_4_wsf_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_4_wsf_a_sf.txt


# echo computing all diagnoses for amba_4_wsf_a.xml ...
# echo ================computing all diagnoses for amba_4_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wsf_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_4_wsf_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_4_wsf_a.txt


#-------------------------------
# testing with amba_4_wsf_b.xml
#-------------------------------

echo computing single fault diagnoses for amba_4_wsf_b.xml ...
echo ================computing single fault diagnoses for amba_4_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_4_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_4_wsf_b_sf.txt

# echo computing all diagnoses for amba_4_wsf_b.xml ...
# echo ================computing all diagnoses for amba_4_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wsf_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_4_wsf_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_4_wsf_b.txt


#-------------------------------
# testing with amba_4_wst_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_4_wst_a.xml ...
echo ================computing single fault diagnoses for amba_4_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_4_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_4_wst_a_sf.txt

# echo computing all diagnoses for amba_4_wst_a.xml ...
# echo ================computing all diagnoses for amba_4_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wst_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_4_wst_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_4_wst_a.txt

#-------------------------------
# testing with amba_4_wst_b.xml
#-------------------------------

echo computing single fault diagnoses for amba_4_wst_b.xml ...
echo ================computing single fault diagnoses for amba_4_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_4_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_4_wst_b_sf.txt

# echo computing all diagnoses for amba_4_wst_b.xml ...
# echo ================computing all diagnoses for amba_4_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wst_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_4_wst_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_4_wst_b.txt


#----------------------------------------------------------------------------------------------------
#                                         GENBUF_60 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_60_woef_a.xml
#----------------------------------

echo computing single fault diagnoses for genbuf_60_woef_a.xml ...
echo ================computing single fault diagnoses for genbuf_60_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_60_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_60_woef_a_sf.txt

# echo computing all diagnoses for genbuf_60_woef_a.xml ...
# echo ================computing all diagnoses for genbuf_60_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_woef_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_60_woef_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_60_woef_a.txt

#---------------------------------
# testing with genbuf_60_wsf_a.xml
#---------------------------------

# echo computing single fault diagnoses for genbuf_60_wsf_a.xml ...
# echo ================computing single fault diagnoses for genbuf_60_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null

# echo computing all diagnoses for genbuf_60_wsf_a.xml ...
# echo ================computing all diagnoses for genbuf_60_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wsf_a.xml -o ./out0.v --dm Duv 1>/dev/null

#---------------------------------
# testing with genbuf_60_wsf_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_60_wsf_b.xml ...
echo ================computing single fault diagnoses for genbuf_60_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_60_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_60_wsf_b_sf.txt

# echo computing all diagnoses for genbuf_60_wsf_b.xml ...
# echo ================computing all diagnoses for genbuf_60_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wsf_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_60_wsf_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_60_wsf_a.txt

#---------------------------------
# testing with genbuf_60_wst_a.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_60_wst_a.xml ...
echo ================computing single fault diagnoses for genbuf_60_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_60_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_60_wst_a_sf.txt

# echo computing all diagnoses for genbuf_60_wst_a.xml ...
# echo ================computing all diagnoses for genbuf_60_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wst_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_60_wst_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_60_wst_a.txt

#---------------------------------
# testing with genbuf_60_wst_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_60_wst_b.xml ...
echo ================computing single fault diagnoses for genbuf_60_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_60_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_60_wst_b_sf.txt

# echo computing all diagnoses for genbuf_60_wst_b.xml ...
# echo ================computing all diagnoses for genbuf_60_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wst_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_60_wst_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_60_wst_b.txt


#----------------------------------------------------------------------------------------------------
#                                         AMBA_5 variants
#----------------------------------------------------------------------------------------------------

#-------------------------------
# testing with amba_5_woef_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_5_woef_a.xml ...
echo ================computing single fault diagnoses for amba_5_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_5_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_5_woef_a_sf.txt

# echo computing all diagnoses for amba_5_woef_a.xml ...
# echo ================computing all diagnoses for amba_5_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_woef_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_5_woef_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_5_woef_a.txt

#-------------------------------
# testing with amba_5_wsf_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_5_wsf_a.xml ...
echo ================computing single fault diagnoses for amba_5_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_5_wsf_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_5_wsf_a_sf.txt

# echo computing all diagnoses for amba_5_wsf_a.xml ...
# echo ================computing all diagnoses for amba_5_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wsf_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_5_wsf_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_5_wsf_a.txt

#-------------------------------
# testing with amba_5_wsf_b.xml
#-------------------------------

echo computing single fault diagnoses for amba_5_wsf_b.xml ...
echo ================computing single fault diagnoses for amba_5_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_5_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_5_wsf_b_sf.txt

# echo computing all diagnoses for amba_5_wsf_b.xml ...
# echo ================computing all diagnoses for amba_5_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wsf_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_5_wsf_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_5_wsf_b.txt

#-------------------------------
# testing with amba_5_wst_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_5_wst_a.xml ...
echo ================computing single fault diagnoses for amba_5_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_5_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_5_wst_a_sf.txt

# echo computing all diagnoses for amba_5_wst_a.xml ...
# echo ================computing all diagnoses for amba_5_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wst_a.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_5_wst_a.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_5_wst_a.txt

#-------------------------------
# testing with amba_5_wst_b.xml
#-------------------------------

echo computing single fault diagnoses for amba_5_wst_b.xml ...
echo ================computing single fault diagnoses for amba_5_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_5_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_5_wst_b_sf.txt

# echo computing all diagnoses for amba_5_wst_b.xml ...
# echo ================computing all diagnoses for amba_5_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wst_b.xml -o ./out0.v --dm Duvm50 1>/dev/null
# cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_5_wst_b.txt
# cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_5_wst_b.txt



#----------------------------------------------------------------------------------------------------
#                                         GENBUF_80 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_80_woef_a.xml
#----------------------------------

echo computing single fault diagnoses for genbuf_80_woef_a.xml ...
echo ================computing single fault diagnoses for genbuf_80_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_80_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_80_woef_a_sf.txt

# echo computing all diagnoses for genbuf_80_woef_a.xml ...
# echo ================computing all diagnoses for genbuf_80_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_woef_a.xml -o ./out0.v --dm Duv 1>/dev/null

#---------------------------------
# testing with genbuf_80_wsf_a.xml
#---------------------------------

# echo computing single fault diagnoses for genbuf_80_wsf_a.xml ...
# echo ================computing single fault diagnoses for genbuf_80_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null

# echo computing all diagnoses for genbuf_80_wsf_a.xml ...
# echo ================computing all diagnoses for genbuf_80_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wsf_a.xml -o ./out0.v --dm Duv 1>/dev/null

#---------------------------------
# testing with genbuf_80_wsf_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_80_wsf_b.xml ...
echo ================computing single fault diagnoses for genbuf_80_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_80_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_80_wsf_b_sf.txt


# echo computing all diagnoses for genbuf_80_wsf_b.xml ...
# echo ================computing all diagnoses for genbuf_80_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wsf_b.xml -o ./out0.v --dm Duv 1>/dev/null

#---------------------------------
# testing with genbuf_80_wst_a.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_80_wst_a.xml ...
echo ================computing single fault diagnoses for genbuf_80_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_80_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_80_wst_a_sf.txt

# echo computing all diagnoses for genbuf_80_wst_a.xml ...
# echo ================computing all diagnoses for genbuf_80_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wst_a.xml -o ./out0.v --dm Duv 1>/dev/null

#---------------------------------
# testing with genbuf_80_wst_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_80_wst_b.xml ...
echo ================computing single fault diagnoses for genbuf_80_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_80_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_80_wst_b_sf.txt

# echo computing all diagnoses for genbuf_80_wst_b.xml ...
# echo ================computing all diagnoses for genbuf_80_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wst_b.xml -o ./out0.v --dm Duv 1>/dev/null


#----------------------------------------------------------------------------------------------------
#                                         AMBA_6 variants
#----------------------------------------------------------------------------------------------------

#-------------------------------
# testing with amba_6_woef_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_6_woef_a.xml ...
echo ================computing single fault diagnoses for amba_6_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_6_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_6_woef_a_sf.txt

# echo computing all diagnoses for amba_6_woef_a.xml ...
# echo ================computing all diagnoses for amba_6_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_woef_a.xml -o ./out0.v --dm Duv 1>/dev/null

#-------------------------------
# testing with amba_6_wsf_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_6_wsf_a.xml ...
echo ================computing single fault diagnoses for amba_6_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_6_wsf_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_6_wsf_a_sf.txt

# echo computing all diagnoses for amba_6_wsf_a.xml ...
# echo ================computing all diagnoses for amba_6_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wsf_a.xml -o ./out0.v --dm Duv 1>/dev/null

#-------------------------------
# testing with amba_6_wsf_b.xml
#-------------------------------

echo computing single fault diagnoses for amba_6_wsf_b.xml ...
echo ================computing single fault diagnoses for amba_6_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_6_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_6_wsf_b_sf.txt

# echo computing all diagnoses for amba_6_wsf_b.xml ...
# echo ================computing all diagnoses for amba_6_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wsf_b.xml -o ./out0.v --dm Duv 1>/dev/null

#-------------------------------
# testing with amba_6_wst_a.xml
#-------------------------------

echo computing single fault diagnoses for amba_6_wst_a.xml ...
echo ================computing single fault diagnoses for amba_6_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_6_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_6_wst_a_sf.txt

# echo computing all diagnoses for amba_6_wst_a.xml ...
# echo ================computing all diagnoses for amba_6_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wst_a.xml -o ./out0.v --dm Duv 1>/dev/null

#-------------------------------
# testing with amba_6_wst_b.xml
#-------------------------------

echo computing single fault diagnoses for amba_6_wst_b.xml ...
echo ================computing single fault diagnoses for amba_6_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_amba_6_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_amba_6_wst_b_sf.txt

# echo computing all diagnoses for amba_6_wst_b.xml ...
# echo ================computing all diagnoses for amba_6_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wst_b.xml -o ./out0.v --dm Duv 1>/dev/null




#----------------------------------------------------------------------------------------------------
#                                         GENBUF_100 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_100_woef_a.xml
#----------------------------------

echo computing single fault diagnoses for genbuf_100_woef_a.xml ...
echo ================computing single fault diagnoses for genbuf_100_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_woef_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_100_woef_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_100_woef_a_sf.txt

# echo computing all diagnoses for genbuf_100_woef_a.xml ...
# echo ================computing all diagnoses for genbuf_100_woef_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_woef_a.xml -o ./out0.v --dm Duv 1>/dev/null

#---------------------------------
# testing with genbuf_100_wsf_a.xml
#---------------------------------

# echo computing single fault diagnoses for genbuf_100_wsf_a.xml ...
# echo ================computing single fault diagnoses for genbuf_100_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wsf_a.xml -o ./out0.v --dm Duve1 1>/dev/null

# echo computing all diagnoses for genbuf_100_wsf_a.xml ...
# echo ================computing all diagnoses for genbuf_100_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wsf_a.xml -o ./out0.v --dm Duv 1>/dev/null

#---------------------------------
# testing with genbuf_100_wsf_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_100_wsf_b.xml ...
echo ================computing single fault diagnoses for genbuf_100_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wsf_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_100_wsf_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_100_wsf_b_sf.txt

# echo computing all diagnoses for genbuf_100_wsf_b.xml ...
# echo ================computing all diagnoses for genbuf_100_wsf_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wsf_b.xml -o ./out0.v --dm Duv 1>/dev/null

#---------------------------------
# testing with genbuf_100_wst_a.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_100_wst_a.xml ...
echo ================computing single fault diagnoses for genbuf_100_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wst_a.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_100_wst_a_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_100_wst_a_sf.txt

# echo computing all diagnoses for genbuf_100_wst_a.xml ...
# echo ================computing all diagnoses for genbuf_100_wst_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wst_a.xml -o ./out0.v --dm Duv 1>/dev/null

#---------------------------------
# testing with genbuf_100_wst_b.xml
#---------------------------------

echo computing single fault diagnoses for genbuf_100_wst_b.xml ...
echo ================computing single fault diagnoses for genbuf_100_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wst_b.xml -o ./out0.v --dm Duve1 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_genbuf_100_wst_b_sf.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_genbuf_100_wst_b_sf.txt

# echo computing all diagnoses for genbuf_100_wst_b.xml ...
# echo ================computing all diagnoses for genbuf_100_wst_b.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wst_b.xml -o ./out0.v --dm Duv 1>/dev/null

