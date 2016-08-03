#!/bin/bash

cd ../../src/

#----------------------------------------------------------------------------------------------------
#                                         GENBUF_5 variants
#----------------------------------------------------------------------------------------------------


#----------------------------------
# testing with genbuf_5_woef_a.xml
#----------------------------------


echo testing deltadebugging on genbuf_5_woef_a.xml ...
echo ================testing deltadebugging on genbuf_5_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_5_wsf_a.xml
#---------------------------------

echo testing deltadebugging on genbuf_5_wsf_a.xml ...
echo ================testing deltadebugging on genbuf_5_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_5_wsf_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_5_wsf_b.xml ...
echo ================testing deltadebugging on genbuf_5_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_5_wst_a.xml
#---------------------------------

echo testing deltadebugging on genbuf_5_wst_a.xml ...
echo ================testing deltadebugging on genbuf_5_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_5_wst_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_5_wst_b.xml ...
echo ================testing deltadebugging on genbuf_5_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_5_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null


#----------------------------------------------------------------------------------------------------
#                                         AMBA 2 variants
#----------------------------------------------------------------------------------------------------

#-------------------------------
# testing with amba_2_woef_a.xml
#-------------------------------

echo testing deltadebugging on amba_2_woef_a.xml ...
echo ================testing deltadebugging on amba_2_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_2_wsf_a.xml
#-------------------------------

echo testing deltadebugging on amba_2_wsf_a.xml ...
echo ================testing deltadebugging on amba_2_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_2_wsf_b.xml
#-------------------------------

echo testing deltadebugging on amba_2_wsf_b.xml ...
echo ================testing deltadebugging on amba_2_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_2_wst_a.xml
#-------------------------------

echo testing deltadebugging on amba_2_wst_a.xml ...
echo ================testing deltadebugging on amba_2_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_2_wst_b.xml
#-------------------------------

echo testing deltadebugging on amba_2_wst_b.xml ...
echo ================testing deltadebugging on amba_2_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_2_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null

#----------------------------------------------------------------------------------------------------
#                                         GENBUF_20 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_20_woef_a.xml
#----------------------------------

echo testing deltadebugging on genbuf_20_woef_a.xml ...
echo ================testing deltadebugging on genbuf_20_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_20_wsf_a.xml
#---------------------------------

echo testing deltadebugging on genbuf_20_wsf_a.xml ...
echo ================testing deltadebugging on genbuf_20_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_20_wsf_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_20_wsf_b.xml ...
echo ================testing deltadebugging on genbuf_20_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_20_wst_a.xml
#---------------------------------

echo testing deltadebugging on genbuf_20_wst_a.xml ...
echo ================testing deltadebugging on genbuf_20_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_20_wst_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_20_wst_b.xml ...
echo ================testing deltadebugging on genbuf_20_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_20_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null


#----------------------------------------------------------------------------------------------------
#                                         AMBA_3 variants
#----------------------------------------------------------------------------------------------------

#-------------------------------
# testing with amba_3_woef_a.xml
#-------------------------------

echo testing deltadebugging on amba_3_woef_a.xml ...
echo ================testing deltadebugging on amba_3_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_3_wsf_a.xml
#-------------------------------

echo testing deltadebugging on amba_3_wsf_a.xml ...
echo ================testing deltadebugging on amba_3_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_3_wsf_b.xml
#-------------------------------

echo testing deltadebugging on amba_3_wsf_b.xml ...
echo ================testing deltadebugging on amba_3_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_3_wst_a.xml
#-------------------------------

echo testing deltadebugging on amba_3_wst_a.xml ...
echo ================testing deltadebugging on amba_3_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_3_wst_b.xml
#-------------------------------

echo testing deltadebugging on amba_3_wst_b.xml ...
echo ================testing deltadebugging on amba_3_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_3_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null


#----------------------------------------------------------------------------------------------------
#                                         GENBUF_40 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_40_woef_a.xml
#----------------------------------

echo testing deltadebugging on genbuf_40_woef_a.xml ...
echo ================testing deltadebugging on genbuf_40_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_40_wsf_a.xml
#---------------------------------

# echo testing deltadebugging on genbuf_40_wsf_a.xml ...
# echo ================testing deltadebugging on genbuf_40_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_40_wsf_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_40_wsf_b.xml ...
echo ================testing deltadebugging on genbuf_40_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_40_wst_a.xml
#---------------------------------

echo testing deltadebugging on genbuf_40_wst_a.xml ...
echo ================testing deltadebugging on genbuf_40_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_40_wst_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_40_wst_b.xml ...
echo ================testing deltadebugging on genbuf_40_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_40_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null


#----------------------------------------------------------------------------------------------------
#                                         AMBA_4 variants
#----------------------------------------------------------------------------------------------------

#-------------------------------
# testing with amba_4_woef_a.xml
#-------------------------------

echo testing deltadebugging on amba_4_woef_a.xml ...
echo ================testing deltadebugging on amba_4_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_4_wsf_a.xml
#-------------------------------

echo testing deltadebugging on amba_4_wsf_a.xml ...
echo ================testing deltadebugging on amba_4_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_4_wsf_b.xml
#-------------------------------

echo testing deltadebugging on amba_4_wsf_b.xml ...
echo ================testing deltadebugging on amba_4_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_4_wst_a.xml
#-------------------------------

echo testing deltadebugging on amba_4_wst_a.xml ...
echo ================testing deltadebugging on amba_4_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_4_wst_b.xml
#-------------------------------

echo testing deltadebugging on amba_4_wst_b.xml ...
echo ================testing deltadebugging on amba_4_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_4_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null



#----------------------------------------------------------------------------------------------------
#                                         GENBUF_60 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_60_woef_a.xml
#----------------------------------

echo testing deltadebugging on genbuf_60_woef_a.xml ...
echo ================testing deltadebugging on genbuf_60_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_60_wsf_a.xml
#---------------------------------

# echo testing deltadebugging on genbuf_60_wsf_a.xml ...
# echo ================testing deltadebugging on genbuf_60_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_60_wsf_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_60_wsf_b.xml ...
echo ================testing deltadebugging on genbuf_60_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_60_wst_a.xml
#---------------------------------

echo testing deltadebugging on genbuf_60_wst_a.xml ...
echo ================testing deltadebugging on genbuf_60_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_60_wst_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_60_wst_b.xml ...
echo ================testing deltadebugging on genbuf_60_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_60_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null


#----------------------------------------------------------------------------------------------------
#                                         AMBA_5 variants
#----------------------------------------------------------------------------------------------------

#-------------------------------
# testing with amba_5_woef_a.xml
#-------------------------------

echo testing deltadebugging on amba_5_woef_a.xml ...
echo ================testing deltadebugging on amba_5_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_5_wsf_a.xml
#-------------------------------

echo testing deltadebugging on amba_5_wsf_a.xml ...
echo ================testing deltadebugging on amba_5_wsf_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_5_wsf_b.xml
#-------------------------------

echo testing deltadebugging on amba_5_wsf_b.xml ...
echo ================testing deltadebugging on amba_5_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_5_wst_a.xml
#-------------------------------

echo testing deltadebugging on amba_5_wst_a.xml ...
echo ================testing deltadebugging on amba_5_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_5_wst_b.xml
#-------------------------------

echo testing deltadebugging on amba_5_wst_b.xml ...
echo ================testing deltadebugging on amba_5_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_5_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null



#----------------------------------------------------------------------------------------------------
#                                         GENBUF_80 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_80_woef_a.xml
#----------------------------------

echo testing deltadebugging on genbuf_80_woef_a.xml ...
echo ================testing deltadebugging on genbuf_80_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_80_wsf_a.xml
#---------------------------------

# echo testing deltadebugging on genbuf_80_wsf_a.xml ...
# echo ================testing deltadebugging on genbuf_80_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_80_wsf_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_80_wsf_b.xml ...
echo ================testing deltadebugging on genbuf_80_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_80_wst_a.xml
#---------------------------------

echo testing deltadebugging on genbuf_80_wst_a.xml ...
echo ================testing deltadebugging on genbuf_80_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_80_wst_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_80_wst_b.xml ...
echo ================testing deltadebugging on genbuf_80_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_80_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null


#----------------------------------------------------------------------------------------------------
#                                         AMBA_6 variants
#----------------------------------------------------------------------------------------------------

#-------------------------------
# testing with amba_6_woef_a.xml
#-------------------------------

echo testing deltadebugging on amba_6_woef_a.xml ...
echo ================testing deltadebugging on amba_6_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_6_wsf_a.xml
#-------------------------------

# echo testing deltadebugging on amba_6_wsf_a.xml ...
# echo ================testing deltadebugging on amba_6_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_6_wsf_b.xml
#-------------------------------

echo testing deltadebugging on amba_6_wsf_b.xml ...
echo ================testing deltadebugging on amba_6_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_6_wst_a.xml
#-------------------------------

echo testing deltadebugging on amba_6_wst_a.xml ...
echo ================testing deltadebugging on amba_6_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#-------------------------------
# testing with amba_6_wst_b.xml
#-------------------------------

echo testing deltadebugging on amba_6_wst_b.xml ...
echo ================testing deltadebugging on amba_6_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/amba_6_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null




#----------------------------------------------------------------------------------------------------
#                                         GENBUF_100 variants
#----------------------------------------------------------------------------------------------------

#----------------------------------
# testing with genbuf_100_woef_a.xml
#----------------------------------

echo testing deltadebugging on genbuf_100_woef_a.xml ...
echo ================testing deltadebugging on genbuf_100_woef_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_woef_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_100_wsf_a.xml
#---------------------------------

# echo testing deltadebugging on genbuf_100_wsf_a.xml ...
# echo ================testing deltadebugging on genbuf_100_wsf_a.xml================ >> ./performance.log
# python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wsf_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_100_wsf_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_100_wsf_b.xml ...
echo ================testing deltadebugging on genbuf_100_wsf_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wsf_b.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_100_wst_a.xml
#---------------------------------

echo testing deltadebugging on genbuf_100_wst_a.xml ...
echo ================testing deltadebugging on genbuf_100_wst_a.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wst_a.xml -o ./out0.v --dm Muv 1>/dev/null

#---------------------------------
# testing with genbuf_100_wst_b.xml
#---------------------------------

echo testing deltadebugging on genbuf_100_wst_b.xml ...
echo ================testing deltadebugging on genbuf_100_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i ../specs/unrealizable/xml/genbuf_100_wst_b.xml -o ./out0.v --dm Muv 1>/dev/null

