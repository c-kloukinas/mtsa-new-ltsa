#!/bin/bash
mkdir -p cfg
mkdir -p xml

#########################################################
# Specs for ANZU
#########################################################
echo generating ./cfg/amba_1.cfg
perl ./amba.pl 1 >./cfg/amba_1.cfg
echo generating ./cfg/amba_2.cfg
perl ./amba.pl 2 >./cfg/amba_2.cfg
echo generating ./cfg/amba_3.cfg
perl ./amba.pl 3 >./cfg/amba_3.cfg
echo generating ./cfg/amba_4.cfg
perl ./amba.pl 4 >./cfg/amba_4.cfg
echo generating ./cfg/amba_5.cfg
perl ./amba.pl 5 >./cfg/amba_5.cfg
echo generating ./cfg/amba_6.cfg
perl ./amba.pl 6 >./cfg/amba_6.cfg
echo generating ./cfg/amba_7.cfg
perl ./amba.pl 7 >./cfg/amba_7.cfg
echo generating ./cfg/amba_8.cfg
perl ./amba.pl 8 >./cfg/amba_8.cfg
echo generating ./cfg/amba_9.cfg
perl ./amba.pl 9 >./cfg/amba_9.cfg
echo generating ./cfg/amba_10.cfg
perl ./amba.pl 10 >./cfg/amba_10.cfg

echo generating ./cfg/amba_1_woef_a.cfg
perl ./amba_woef_a.pl 1 >./cfg/amba_1_woef_a.cfg
echo generating ./cfg/amba_2_woef_a.cfg
perl ./amba_woef_a.pl 2 >./cfg/amba_2_woef_a.cfg
echo generating ./cfg/amba_3_woef_a.cfg
perl ./amba_woef_a.pl 3 >./cfg/amba_3_woef_a.cfg
echo generating ./cfg/amba_4_woef_a.cfg
perl ./amba_woef_a.pl 4 >./cfg/amba_4_woef_a.cfg
echo generating ./cfg/amba_5_woef_a.cfg
perl ./amba_woef_a.pl 5 >./cfg/amba_5_woef_a.cfg
echo generating ./cfg/amba_6_woef_a.cfg
perl ./amba_woef_a.pl 6 >./cfg/amba_6_woef_a.cfg
echo generating ./cfg/amba_7_woef_a.cfg
perl ./amba_woef_a.pl 7 >./cfg/amba_7_woef_a.cfg
echo generating ./cfg/amba_8_woef_a.cfg
perl ./amba_woef_a.pl 8 >./cfg/amba_8_woef_a.cfg
echo generating ./cfg/amba_9_woef_a.cfg
perl ./amba_woef_a.pl 9 >./cfg/amba_9_woef_a.cfg
echo generating ./cfg/amba_10_woef_a.cfg
perl ./amba_woef_a.pl 10 >./cfg/amba_10_woef_a.cfg

echo generating ./cfg/amba_1_wsf_a.cfg
perl ./amba_wsf_a.pl 1 >./cfg/amba_1_wsf_a.cfg
echo generating ./cfg/amba_2_wsf_a.cfg
perl ./amba_wsf_a.pl 2 >./cfg/amba_2_wsf_a.cfg
echo generating ./cfg/amba_3_wsf_a.cfg
perl ./amba_wsf_a.pl 3 >./cfg/amba_3_wsf_a.cfg
echo generating ./cfg/amba_4_wsf_a.cfg
perl ./amba_wsf_a.pl 4 >./cfg/amba_4_wsf_a.cfg
echo generating ./cfg/amba_5_wsf_a.cfg
perl ./amba_wsf_a.pl 5 >./cfg/amba_5_wsf_a.cfg
echo generating ./cfg/amba_6_wsf_a.cfg
perl ./amba_wsf_a.pl 6 >./cfg/amba_6_wsf_a.cfg
echo generating ./cfg/amba_7_wsf_a.cfg
perl ./amba_wsf_a.pl 7 >./cfg/amba_7_wsf_a.cfg
echo generating ./cfg/amba_8_wsf_a.cfg
perl ./amba_wsf_a.pl 8 >./cfg/amba_8_wsf_a.cfg
echo generating ./cfg/amba_9_wsf_a.cfg
perl ./amba_wsf_a.pl 9 >./cfg/amba_9_wsf_a.cfg
echo generating ./cfg/amba_10_wsf_a.cfg
perl ./amba_wsf_a.pl 10 >./cfg/amba_10_wsf_a.cfg

echo generating ./cfg/amba_1_wsf_b.cfg
perl ./amba_wsf_b.pl 1 >./cfg/amba_1_wsf_b.cfg
echo generating ./cfg/amba_2_wsf_b.cfg
perl ./amba_wsf_b.pl 2 >./cfg/amba_2_wsf_b.cfg
echo generating ./cfg/amba_3_wsf_b.cfg
perl ./amba_wsf_b.pl 3 >./cfg/amba_3_wsf_b.cfg
echo generating ./cfg/amba_4_wsf_b.cfg
perl ./amba_wsf_b.pl 4 >./cfg/amba_4_wsf_b.cfg
echo generating ./cfg/amba_5_wsf_b.cfg
perl ./amba_wsf_b.pl 5 >./cfg/amba_5_wsf_b.cfg
echo generating ./cfg/amba_6_wsf_b.cfg
perl ./amba_wsf_b.pl 6 >./cfg/amba_6_wsf_b.cfg
echo generating ./cfg/amba_7_wsf_b.cfg
perl ./amba_wsf_b.pl 7 >./cfg/amba_7_wsf_b.cfg
echo generating ./cfg/amba_8_wsf_b.cfg
perl ./amba_wsf_b.pl 8 >./cfg/amba_8_wsf_b.cfg
echo generating ./cfg/amba_9_wsf_b.cfg
perl ./amba_wsf_b.pl 9 >./cfg/amba_9_wsf_b.cfg
echo generating ./cfg/amba_10_wsf_b.cfg
perl ./amba_wsf_b.pl 10 >./cfg/amba_10_wsf_b.cfg

echo generating ./cfg/amba_1_wst_a.cfg
perl ./amba_wst_a.pl 1 >./cfg/amba_1_wst_a.cfg
echo generating ./cfg/amba_2_wst_a.cfg
perl ./amba_wst_a.pl 2 >./cfg/amba_2_wst_a.cfg
echo generating ./cfg/amba_3_wst_a.cfg
perl ./amba_wst_a.pl 3 >./cfg/amba_3_wst_a.cfg
echo generating ./cfg/amba_4_wst_a.cfg
perl ./amba_wst_a.pl 4 >./cfg/amba_4_wst_a.cfg
echo generating ./cfg/amba_5_wst_a.cfg
perl ./amba_wst_a.pl 5 >./cfg/amba_5_wst_a.cfg
echo generating ./cfg/amba_6_wst_a.cfg
perl ./amba_wst_a.pl 6 >./cfg/amba_6_wst_a.cfg
echo generating ./cfg/amba_7_wst_a.cfg
perl ./amba_wst_a.pl 7 >./cfg/amba_7_wst_a.cfg
echo generating ./cfg/amba_8_wst_a.cfg
perl ./amba_wst_a.pl 8 >./cfg/amba_8_wst_a.cfg
echo generating ./cfg/amba_9_wst_a.cfg
perl ./amba_wst_a.pl 9 >./cfg/amba_9_wst_a.cfg
echo generating ./cfg/amba_10_wst_a.cfg
perl ./amba_wst_a.pl 10 >./cfg/amba_10_wst_a.cfg

echo generating ./cfg/amba_1_wst_b.cfg
perl ./amba_wst_b.pl 1 >./cfg/amba_1_wst_b.cfg
echo generating ./cfg/amba_2_wst_b.cfg
perl ./amba_wst_b.pl 2 >./cfg/amba_2_wst_b.cfg
echo generating ./cfg/amba_3_wst_b.cfg
perl ./amba_wst_b.pl 3 >./cfg/amba_3_wst_b.cfg
echo generating ./cfg/amba_4_wst_b.cfg
perl ./amba_wst_b.pl 4 >./cfg/amba_4_wst_b.cfg
echo generating ./cfg/amba_5_wst_b.cfg
perl ./amba_wst_b.pl 5 >./cfg/amba_5_wst_b.cfg
echo generating ./cfg/amba_6_wst_b.cfg
perl ./amba_wst_b.pl 6 >./cfg/amba_6_wst_b.cfg
echo generating ./cfg/amba_7_wst_b.cfg
perl ./amba_wst_b.pl 7 >./cfg/amba_7_wst_b.cfg
echo generating ./cfg/amba_8_wst_b.cfg
perl ./amba_wst_b.pl 8 >./cfg/amba_8_wst_b.cfg
echo generating ./cfg/amba_9_wst_b.cfg
perl ./amba_wst_b.pl 9 >./cfg/amba_9_wst_b.cfg
echo generating ./cfg/amba_10_wst_b.cfg
perl ./amba_wst_b.pl 10 >./cfg/amba_10_wst_b.cfg

perl ./genbuf.pl 5 ./cfg/genbuf_5
perl ./genbuf.pl 10 ./cfg/genbuf_10
perl ./genbuf.pl 20 ./cfg/genbuf_20
perl ./genbuf.pl 30 ./cfg/genbuf_30
perl ./genbuf.pl 40 ./cfg/genbuf_40
perl ./genbuf.pl 50 ./cfg/genbuf_50
perl ./genbuf.pl 60 ./cfg/genbuf_60
perl ./genbuf.pl 70 ./cfg/genbuf_70
perl ./genbuf.pl 80 ./cfg/genbuf_80
perl ./genbuf.pl 90 ./cfg/genbuf_90
perl ./genbuf.pl 100 ./cfg/genbuf_100

perl ./genbuf_woef_a.pl 5 ./cfg/genbuf_5_woef_a
perl ./genbuf_woef_a.pl 10 ./cfg/genbuf_10_woef_a
perl ./genbuf_woef_a.pl 20 ./cfg/genbuf_20_woef_a
perl ./genbuf_woef_a.pl 30 ./cfg/genbuf_30_woef_a
perl ./genbuf_woef_a.pl 40 ./cfg/genbuf_40_woef_a
perl ./genbuf_woef_a.pl 50 ./cfg/genbuf_50_woef_a
perl ./genbuf_woef_a.pl 60 ./cfg/genbuf_60_woef_a
perl ./genbuf_woef_a.pl 70 ./cfg/genbuf_70_woef_a
perl ./genbuf_woef_a.pl 80 ./cfg/genbuf_80_woef_a
perl ./genbuf_woef_a.pl 90 ./cfg/genbuf_90_woef_a
perl ./genbuf_woef_a.pl 100 ./cfg/genbuf_100_woef_a


perl ./genbuf_wsf_a.pl 5 ./cfg/genbuf_5_wsf_a
perl ./genbuf_wsf_a.pl 10 ./cfg/genbuf_10_wsf_a
perl ./genbuf_wsf_a.pl 20 ./cfg/genbuf_20_wsf_a
perl ./genbuf_wsf_a.pl 30 ./cfg/genbuf_30_wsf_a
perl ./genbuf_wsf_a.pl 40 ./cfg/genbuf_40_wsf_a
perl ./genbuf_wsf_a.pl 50 ./cfg/genbuf_50_wsf_a
perl ./genbuf_wsf_a.pl 60 ./cfg/genbuf_60_wsf_a
perl ./genbuf_wsf_a.pl 70 ./cfg/genbuf_70_wsf_a
perl ./genbuf_wsf_a.pl 80 ./cfg/genbuf_80_wsf_a
perl ./genbuf_wsf_a.pl 90 ./cfg/genbuf_90_wsf_a
perl ./genbuf_wsf_a.pl 100 ./cfg/genbuf_100_wsf_a

perl ./genbuf_wsf_b.pl 5 ./cfg/genbuf_5_wsf_b
perl ./genbuf_wsf_b.pl 10 ./cfg/genbuf_10_wsf_b
perl ./genbuf_wsf_b.pl 20 ./cfg/genbuf_20_wsf_b
perl ./genbuf_wsf_b.pl 30 ./cfg/genbuf_30_wsf_b
perl ./genbuf_wsf_b.pl 40 ./cfg/genbuf_40_wsf_b
perl ./genbuf_wsf_b.pl 50 ./cfg/genbuf_50_wsf_b
perl ./genbuf_wsf_b.pl 60 ./cfg/genbuf_60_wsf_b
perl ./genbuf_wsf_b.pl 70 ./cfg/genbuf_70_wsf_b
perl ./genbuf_wsf_b.pl 80 ./cfg/genbuf_80_wsf_b
perl ./genbuf_wsf_b.pl 90 ./cfg/genbuf_90_wsf_b
perl ./genbuf_wsf_b.pl 100 ./cfg/genbuf_100_wsf_b


perl ./genbuf_wst_a.pl 5 ./cfg/genbuf_5_wst_a
perl ./genbuf_wst_a.pl 10 ./cfg/genbuf_10_wst_a
perl ./genbuf_wst_a.pl 20 ./cfg/genbuf_20_wst_a
perl ./genbuf_wst_a.pl 30 ./cfg/genbuf_30_wst_a
perl ./genbuf_wst_a.pl 40 ./cfg/genbuf_40_wst_a
perl ./genbuf_wst_a.pl 50 ./cfg/genbuf_50_wst_a
perl ./genbuf_wst_a.pl 60 ./cfg/genbuf_60_wst_a
perl ./genbuf_wst_a.pl 70 ./cfg/genbuf_70_wst_a
perl ./genbuf_wst_a.pl 80 ./cfg/genbuf_80_wst_a
perl ./genbuf_wst_a.pl 90 ./cfg/genbuf_90_wst_a
perl ./genbuf_wst_a.pl 100 ./cfg/genbuf_100_wst_a


perl ./genbuf_wst_b.pl 5 ./cfg/genbuf_5_wst_b
perl ./genbuf_wst_b.pl 10 ./cfg/genbuf_10_wst_b
perl ./genbuf_wst_b.pl 20 ./cfg/genbuf_20_wst_b
perl ./genbuf_wst_b.pl 30 ./cfg/genbuf_30_wst_b
perl ./genbuf_wst_b.pl 40 ./cfg/genbuf_40_wst_b
perl ./genbuf_wst_b.pl 50 ./cfg/genbuf_50_wst_b
perl ./genbuf_wst_b.pl 60 ./cfg/genbuf_60_wst_b
perl ./genbuf_wst_b.pl 70 ./cfg/genbuf_70_wst_b
perl ./genbuf_wst_b.pl 80 ./cfg/genbuf_80_wst_b
perl ./genbuf_wst_b.pl 90 ./cfg/genbuf_90_wst_b
perl ./genbuf_wst_b.pl 100 ./cfg/genbuf_100_wst_b



#########################################################
# Specs for MARDUK
#########################################################
echo generating ./xml/amba_1.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_1.cfg -o ./xml/amba_1.xml 1> /dev/null
echo generating ./xml/amba_2.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_2.cfg -o ./xml/amba_2.xml 1> /dev/null
echo generating ./xml/amba_3.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_3.cfg -o ./xml/amba_3.xml 1> /dev/null
echo generating ./xml/amba_4.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_4.cfg -o ./xml/amba_4.xml 1> /dev/null
echo generating ./xml/amba_5.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_5.cfg -o ./xml/amba_5.xml 1> /dev/null
echo generating ./xml/amba_6.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_6.cfg -o ./xml/amba_6.xml 1> /dev/null
echo generating ./xml/amba_7.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_7.cfg -o ./xml/amba_7.xml 1> /dev/null
echo generating ./xml/amba_8.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_8.cfg -o ./xml/amba_8.xml 1> /dev/null
echo generating ./xml/amba_9.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_9.cfg -o ./xml/amba_9.xml 1> /dev/null
echo generating ./xml/amba_10.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_10.cfg -o ./xml/amba_10.xml 1> /dev/null

echo generating ./xml/amba_1_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_1_woef_a.cfg -o ./xml/amba_1_woef_a.xml 1> /dev/null
echo generating ./xml/amba_2_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_2_woef_a.cfg -o ./xml/amba_2_woef_a.xml 1> /dev/null
echo generating ./xml/amba_3_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_3_woef_a.cfg -o ./xml/amba_3_woef_a.xml 1> /dev/null
echo generating ./xml/amba_4_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_4_woef_a.cfg -o ./xml/amba_4_woef_a.xml  1> /dev/null
echo generating ./xml/amba_5_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_5_woef_a.cfg -o ./xml/amba_5_woef_a.xml 1> /dev/null
echo generating ./xml/amba_6_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_6_woef_a.cfg -o ./xml/amba_6_woef_a.xml 1> /dev/null
echo generating ./xml/amba_7_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_7_woef_a.cfg -o ./xml/amba_7_woef_a.xml 1> /dev/null
echo generating ./xml/amba_8_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_8_woef_a.cfg -o ./xml/amba_8_woef_a.xml 1> /dev/null
echo generating ./xml/amba_9_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_9_woef_a.cfg -o ./xml/amba_9_woef_a.xml 1> /dev/null
echo generating ./xml/amba_10_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_10_woef_a.cfg -o ./xml/amba_10_woef_a.xml 1> /dev/null



echo generating ./xml/amba_1_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_1_wsf_a.cfg -o ./xml/amba_1_wsf_a.xml 1> /dev/null
echo generating ./xml/amba_2_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_2_wsf_a.cfg -o ./xml/amba_2_wsf_a.xml 1> /dev/null
echo generating ./xml/amba_3_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_3_wsf_a.cfg -o ./xml/amba_3_wsf_a.xml 1> /dev/null
echo generating ./xml/amba_4_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_4_wsf_a.cfg -o ./xml/amba_4_wsf_a.xml 1> /dev/null
echo generating ./xml/amba_5_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_5_wsf_a.cfg -o ./xml/amba_5_wsf_a.xml 1> /dev/null
echo generating ./xml/amba_6_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_6_wsf_a.cfg -o ./xml/amba_6_wsf_a.xml 1> /dev/null
echo generating ./xml/amba_7_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_7_wsf_a.cfg -o ./xml/amba_7_wsf_a.xml 1> /dev/null
echo generating ./xml/amba_8_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_8_wsf_a.cfg -o ./xml/amba_8_wsf_a.xml 1> /dev/null
echo generating ./xml/amba_9_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_9_wsf_a.cfg -o ./xml/amba_9_wsf_a.xml 1> /dev/null
echo generating ./xml/amba_10_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_10_wsf_a.cfg -o ./xml/amba_10_wsf_a.xml 1> /dev/null

echo generating ./xml/amba_1_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_1_wsf_b.cfg -o ./xml/amba_1_wsf_b.xml 1> /dev/null
echo generating ./xml/amba_2_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_2_wsf_b.cfg -o ./xml/amba_2_wsf_b.xml 1> /dev/null
echo generating ./xml/amba_3_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_3_wsf_b.cfg -o ./xml/amba_3_wsf_b.xml 1> /dev/null
echo generating ./xml/amba_4_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_4_wsf_b.cfg -o ./xml/amba_4_wsf_b.xml 1> /dev/null
echo generating ./xml/amba_5_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_5_wsf_b.cfg -o ./xml/amba_5_wsf_b.xml 1> /dev/null
echo generating ./xml/amba_6_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_6_wsf_b.cfg -o ./xml/amba_6_wsf_b.xml 1> /dev/null
echo generating ./xml/amba_7_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_7_wsf_b.cfg -o ./xml/amba_7_wsf_b.xml 1> /dev/null
echo generating ./xml/amba_8_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_8_wsf_b.cfg -o ./xml/amba_8_wsf_b.xml 1> /dev/null
echo generating ./xml/amba_9_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_9_wsf_b.cfg -o ./xml/amba_9_wsf_b.xml 1> /dev/null
echo generating ./xml/amba_10_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_10_wsf_b.cfg -o ./xml/amba_10_wsf_b.xml 1> /dev/null




echo generating ./xml/amba_1_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_1_wst_a.cfg -o ./xml/amba_1_wst_a.xml 1> /dev/null
echo generating ./xml/amba_2_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_2_wst_a.cfg -o ./xml/amba_2_wst_a.xml 1> /dev/null
echo generating ./xml/amba_3_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_3_wst_a.cfg -o ./xml/amba_3_wst_a.xml 1> /dev/null
echo generating ./xml/amba_4_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_4_wst_a.cfg -o ./xml/amba_4_wst_a.xml 1> /dev/null
echo generating ./xml/amba_5_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_5_wst_a.cfg -o ./xml/amba_5_wst_a.xml 1> /dev/null
echo generating ./xml/amba_6_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_6_wst_a.cfg -o ./xml/amba_6_wst_a.xml 1> /dev/null
echo generating ./xml/amba_7_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_7_wst_a.cfg -o ./xml/amba_7_wst_a.xml 1> /dev/null
echo generating ./xml/amba_8_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_8_wst_a.cfg -o ./xml/amba_8_wst_a.xml 1> /dev/null
echo generating ./xml/amba_9_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_9_wst_a.cfg -o ./xml/amba_9_wst_a.xml 1> /dev/null
echo generating ./xml/amba_10_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_10_wst_a.cfg -o ./xml/amba_10_wst_a.xml 1> /dev/null


echo generating ./xml/amba_1_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_1_wst_b.cfg -o ./xml/amba_1_wst_b.xml 1> /dev/null
echo generating ./xml/amba_2_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_2_wst_b.cfg -o ./xml/amba_2_wst_b.xml 1> /dev/null
echo generating ./xml/amba_3_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_3_wst_b.cfg -o ./xml/amba_3_wst_b.xml 1> /dev/null
echo generating ./xml/amba_4_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_4_wst_b.cfg -o ./xml/amba_4_wst_b.xml 1> /dev/null
echo generating ./xml/amba_5_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_5_wst_b.cfg -o ./xml/amba_5_wst_b.xml 1> /dev/null
echo generating ./xml/amba_6_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_6_wst_b.cfg -o ./xml/amba_6_wst_b.xml 1> /dev/null
echo generating ./xml/amba_7_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_7_wst_b.cfg -o ./xml/amba_7_wst_b.xml 1> /dev/null
echo generating ./xml/amba_8_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_8_wst_b.cfg -o ./xml/amba_8_wst_b.xml 1> /dev/null
echo generating ./xml/amba_9_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_9_wst_b.cfg -o ./xml/amba_9_wst_b.xml 1> /dev/null
echo generating ./xml/amba_10_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/amba_10_wst_b.cfg -o ./xml/amba_10_wst_b.xml 1> /dev/null


echo generating ./xml/genbuf_5.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_5.cfg -o ./xml/genbuf_5.xml 1> /dev/null
echo generating ./xml/genbuf_10.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_10.cfg -o ./xml/genbuf_10.xml 1> /dev/null
echo generating ./xml/genbuf_20.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_20.cfg -o ./xml/genbuf_20.xml 1> /dev/null
echo generating ./xml/genbuf_30.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_30.cfg -o ./xml/genbuf_30.xml 1> /dev/null
echo generating ./xml/genbuf_40.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_40.cfg -o ./xml/genbuf_40.xml 1> /dev/null
echo generating ./xml/genbuf_50.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_50.cfg -o ./xml/genbuf_50.xml 1> /dev/null
echo generating ./xml/genbuf_60.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_60.cfg -o ./xml/genbuf_60.xml 1> /dev/null
echo generating ./xml/genbuf_70.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_70.cfg -o ./xml/genbuf_70.xml 1> /dev/null
echo generating ./xml/genbuf_80.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_80.cfg -o ./xml/genbuf_80.xml 1> /dev/null
echo generating ./xml/genbuf_90.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_90.cfg -o ./xml/genbuf_90.xml 1> /dev/null
echo generating ./xml/genbuf_100.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_100.cfg -o ./xml/genbuf_100.xml 1> /dev/null



echo generating ./xml/genbuf_5_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_5_woef_a.cfg -o ./xml/genbuf_5_woef_a.xml 1> /dev/null
echo generating ./xml/genbuf_10_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_10_woef_a.cfg -o ./xml/genbuf_10_woef_a.xml 1> /dev/null
echo generating ./xml/genbuf_20_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_20_woef_a.cfg -o ./xml/genbuf_20_woef_a.xml 1> /dev/null
echo generating ./xml/genbuf_30_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_30_woef_a.cfg -o ./xml/genbuf_30_woef_a.xml 1> /dev/null
echo generating ./xml/genbuf_40_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_40_woef_a.cfg -o ./xml/genbuf_40_woef_a.xml 1> /dev/null
echo generating ./xml/genbuf_50_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_50_woef_a.cfg -o ./xml/genbuf_50_woef_a.xml 1> /dev/null
echo generating ./xml/genbuf_60_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_60_woef_a.cfg -o ./xml/genbuf_60_woef_a.xml 1> /dev/null
echo generating ./xml/genbuf_70_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_70_woef_a.cfg -o ./xml/genbuf_70_woef_a.xml 1> /dev/null
echo generating ./xml/genbuf_80_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_80_woef_a.cfg -o ./xml/genbuf_80_woef_a.xml 1> /dev/null
echo generating ./xml/genbuf_90_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_90_woef_a.cfg -o ./xml/genbuf_90_woef_a.xml 1> /dev/null
echo generating ./xml/genbuf_100_woef_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_100_woef_a.cfg -o ./xml/genbuf_100_woef_a.xml 1> /dev/null


echo generating ./xml/genbuf_5_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_5_wsf_a.cfg -o ./xml/genbuf_5_wsf_a.xml 1> /dev/null
echo generating ./xml/genbuf_10_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_10_wsf_a.cfg -o ./xml/genbuf_10_wsf_a.xml 1> /dev/null
echo generating ./xml/genbuf_20_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_20_wsf_a.cfg -o ./xml/genbuf_20_wsf_a.xml 1> /dev/null
echo generating ./xml/genbuf_30_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_30_wsf_a.cfg -o ./xml/genbuf_30_wsf_a.xml 1> /dev/null
echo generating ./xml/genbuf_40_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_40_wsf_a.cfg -o ./xml/genbuf_40_wsf_a.xml 1> /dev/null
echo generating ./xml/genbuf_50_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_50_wsf_a.cfg -o ./xml/genbuf_50_wsf_a.xml 1> /dev/null
echo generating ./xml/genbuf_60_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_60_wsf_a.cfg -o ./xml/genbuf_60_wsf_a.xml 1> /dev/null
echo generating ./xml/genbuf_70_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_70_wsf_a.cfg -o ./xml/genbuf_70_wsf_a.xml 1> /dev/null
echo generating ./xml/genbuf_80_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_80_wsf_a.cfg -o ./xml/genbuf_80_wsf_a.xml 1> /dev/null
echo generating ./xml/genbuf_90_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_90_wsf_a.cfg -o ./xml/genbuf_90_wsf_a.xml 1> /dev/null
echo generating ./xml/genbuf_100_wsf_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_100_wsf_a.cfg -o ./xml/genbuf_100_wsf_a.xml 1> /dev/null


echo generating ./xml/genbuf_5_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_5_wsf_b.cfg -o ./xml/genbuf_5_wsf_b.xml 1> /dev/null
echo generating ./xml/genbuf_10_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_10_wsf_b.cfg -o ./xml/genbuf_10_wsf_b.xml 1> /dev/null
echo generating ./xml/genbuf_20_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_20_wsf_b.cfg -o ./xml/genbuf_20_wsf_b.xml 1> /dev/null
echo generating ./xml/genbuf_30_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_30_wsf_b.cfg -o ./xml/genbuf_30_wsf_b.xml 1> /dev/null
echo generating ./xml/genbuf_40_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_40_wsf_b.cfg -o ./xml/genbuf_40_wsf_b.xml 1> /dev/null
echo generating ./xml/genbuf_50_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_50_wsf_b.cfg -o ./xml/genbuf_50_wsf_b.xml 1> /dev/null
echo generating ./xml/genbuf_60_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_60_wsf_b.cfg -o ./xml/genbuf_60_wsf_b.xml 1> /dev/null
echo generating ./xml/genbuf_70_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_70_wsf_b.cfg -o ./xml/genbuf_70_wsf_b.xml 1> /dev/null
echo generating ./xml/genbuf_80_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_80_wsf_b.cfg -o ./xml/genbuf_80_wsf_b.xml 1> /dev/null
echo generating ./xml/genbuf_90_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_90_wsf_b.cfg -o ./xml/genbuf_90_wsf_b.xml 1> /dev/null
echo generating ./xml/genbuf_100_wsf_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_100_wsf_b.cfg -o ./xml/genbuf_100_wsf_b.xml 1> /dev/null


echo generating ./xml/genbuf_5_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_5_wst_a.cfg -o ./xml/genbuf_5_wst_a.xml 1> /dev/null
echo generating ./xml/genbuf_10_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_10_wst_a.cfg -o ./xml/genbuf_10_wst_a.xml 1> /dev/null
echo generating ./xml/genbuf_20_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_20_wst_a.cfg -o ./xml/genbuf_20_wst_a.xml 1> /dev/null
echo generating ./xml/genbuf_30_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_30_wst_a.cfg -o ./xml/genbuf_30_wst_a.xml 1> /dev/null
echo generating ./xml/genbuf_40_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_40_wst_a.cfg -o ./xml/genbuf_40_wst_a.xml 1> /dev/null
echo generating ./xml/genbuf_50_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_50_wst_a.cfg -o ./xml/genbuf_50_wst_a.xml 1> /dev/null
echo generating ./xml/genbuf_60_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_60_wst_a.cfg -o ./xml/genbuf_60_wst_a.xml 1> /dev/null
echo generating ./xml/genbuf_70_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_70_wst_a.cfg -o ./xml/genbuf_70_wst_a.xml 1> /dev/null
echo generating ./xml/genbuf_80_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_80_wst_a.cfg -o ./xml/genbuf_80_wst_a.xml 1> /dev/null
echo generating ./xml/genbuf_90_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_90_wst_a.cfg -o ./xml/genbuf_90_wst_a.xml 1> /dev/null
echo generating ./xml/genbuf_100_wst_a.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_100_wst_a.cfg -o ./xml/genbuf_100_wst_a.xml 1> /dev/null


echo generating ./xml/genbuf_5_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_5_wst_b.cfg -o ./xml/genbuf_5_wst_b.xml 1> /dev/null
echo generating ./xml/genbuf_10_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_10_wst_b.cfg -o ./xml/genbuf_10_wst_b.xml 1> /dev/null
echo generating ./xml/genbuf_20_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_20_wst_b.cfg -o ./xml/genbuf_20_wst_b.xml 1> /dev/null
echo generating ./xml/genbuf_30_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_30_wst_b.cfg -o ./xml/genbuf_30_wst_b.xml 1> /dev/null
echo generating ./xml/genbuf_40_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_40_wst_b.cfg -o ./xml/genbuf_40_wst_b.xml 1> /dev/null
echo generating ./xml/genbuf_50_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_50_wst_b.cfg -o ./xml/genbuf_50_wst_b.xml 1> /dev/null
echo generating ./xml/genbuf_60_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_60_wst_b.cfg -o ./xml/genbuf_60_wst_b.xml 1> /dev/null
echo generating ./xml/genbuf_70_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_70_wst_b.cfg -o ./xml/genbuf_70_wst_b.xml 1> /dev/null
echo generating ./xml/genbuf_80_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_80_wst_b.cfg -o ./xml/genbuf_80_wst_b.xml 1> /dev/null
echo generating ./xml/genbuf_90_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_90_wst_b.cfg -o ./xml/genbuf_90_wst_b.xml 1> /dev/null
echo generating ./xml/genbuf_100_wst_b.xml
python ../../src/convert_anzu_input_to_marduk.py  -i ./cfg/genbuf_100_wst_b.cfg -o ./xml/genbuf_100_wst_b.xml 1> /dev/null
