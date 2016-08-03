cd ../../src/
echo computing 3-diagnoses diagnoses for testSplit2.xml ...
echo ================computing 3-diagnoses diagnoses for genbuf_100_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i /home/mariano/phd/meetings/unrealizable/tests/cerrutti/ex3_counterstrat_test.rat -o ./out0.v --dm Duve3 1>/dev/null
cp ./spec_debug_results/conflicts.txt /home/mariano/phd/meetings/unrealizable/tests/cerrutti/ex3_counterstrat_test.conflicts.txt
cp ./spec_debug_results/diagnoses.txt /home/mariano/phd/meetings/unrealizable/tests/cerrutti/ex3_counterstrat_test.diagnoses.txt
echo ================computing 3-diagnoses diagnoses for genbuf_100_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i /home/mariano/phd/meetings/unrealizable/tests/testSplit2.xml -o ./out0.v --dm Duve3 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_testSplit2.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_testSplit2.txt
echo computing 3-diagnoses diagnoses for testSplit.xml ...
echo ================computing 3-diagnoses diagnoses for genbuf_100_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i /home/mariano/phd/meetings/unrealizable/tests/testSplit.xml -o ./out0.v --dm Duve3 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_testSplit.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_testSplit.txt
echo computing 3-diagnoses diagnoses for testNico3.xml ...
echo ================computing 3-diagnoses diagnoses for genbuf_100_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i /home/mariano/phd/meetings/unrealizable/tests/testNico3.xml -o ./out0.v --dm Duve3 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_testNico3.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_testNico3.txt
echo computing 3-diagnoses diagnoses for testNico2.xml ...
echo ================computing 3-diagnoses diagnoses for genbuf_100_wst_b.xml================ >> ./performance.log
python marduk.py -d --r1 --r2 -i /home/mariano/phd/meetings/unrealizable/tests/testNico2.xml -o ./out0.v --dm Duve3 1>/dev/null
cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_testNico2.txt
cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_testNico2.txt
#echo computing 3-diagnoses diagnoses for test.xml ...
#echo ================computing 3-diagnoses diagnoses for genbuf_100_wst_b.xml================ >> ./performance.log
#python marduk.py -d --r1 --r2 -i /home/mariano/phd/meetings/unrealizable/tests/test.xml -o ./out0.v --dm Duve3 1>/dev/null
#cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_test.txt
#cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_test.txt
#echo computing 3-diagnoses diagnoses for testNico.xml ...
#echo ================computing 3-diagnoses diagnoses for genbuf_100_wst_b.xml================ >> ./performance.log
#python marduk.py -d --r1 --r2 -i /home/mariano/phd/meetings/unrealizable/tests/testNico.xml -o ./out0.v --dm Duve3 1>/dev/null
#cp ./spec_debug_results/conflicts.txt ./spec_debug_results/conflicts_testNico.txt
#cp ./spec_debug_results/diagnoses.txt ./spec_debug_results/diagnoses_testNico.txt
