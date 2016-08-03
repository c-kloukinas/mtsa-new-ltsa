.model main
.inputs hready hbusreq0 hlock0 hbusreq1 hlock1 hburst0 hburst1
.outputs hmaster0 hmastlock start decide hlocked hgrant0 hgrant1 stateA1_0 stateA1_1 stateG2_0 stateG2_1 stateG3_0 stateG3_1 stateG3_2 stateG10_1 jx_0 jx_1 jx_2
.names hburst1_ps one zero tmp0
0-1 1
11- 1
.names hburst0_ps one tmp0 tmp1
0-1 1
11- 1
.names tmp1 tmp2
0 1
.names stateA1_1_ps one tmp2 tmp3
0-1 1
11- 1
.names stateA1_1_ps one zero tmp4
0-1 1
11- 1
.names tmp4 tmp5
0 1
.names stateA1_0_ps one tmp5 tmp6
0-1 1
11- 1
.names tmp6 tmp7
0 1
.names hmastlock_ps tmp3 tmp7 tmp8
0-1 1
11- 1
.names stateA1_1_ps one tmp1 tmp9
0-1 1
11- 1
.names hmastlock_ps tmp9 one tmp10
0-1 1
11- 1
.names tmp10 tmp11
0 1
.names hbusreq1_ps tmp8 tmp11 tmp12
0-1 1
11- 1
.names hlock1_ps tmp8 tmp12 tmp13
0-1 1
11- 1
.names decide_ps tmp13 tmp12 tmp14
0-1 1
11- 1
.names hbusreq1_ps tmp6 one tmp15
0-1 1
11- 1
.names hlock1_ps tmp6 tmp15 tmp16
0-1 1
11- 1
.names decide_ps tmp16 tmp15 tmp17
0-1 1
11- 1
.names tmp17 tmp18
0 1
.names hmaster0_ps tmp14 tmp18 tmp19
0-1 1
11- 1
.names stateA1_0_ps one zero tmp20
0-1 1
11- 1
.names hbusreq0_ps one zero tmp21
0-1 1
11- 1
.names stateA1_0_ps tmp21 zero tmp22
0-1 1
11- 1
.names hlock0_ps tmp20 tmp22 tmp23
0-1 1
11- 1
.names tmp23 tmp24
0 1
.names hmastlock_ps one tmp24 tmp25
0-1 1
11- 1
.names tmp22 tmp26
0 1
.names hmastlock_ps one tmp26 tmp27
0-1 1
11- 1
.names decide_ps tmp25 tmp27 tmp28
0-1 1
11- 1
.names stateA1_0_ps one tmp2 tmp29
0-1 1
11- 1
.names stateA1_0_ps tmp21 tmp2 tmp30
0-1 1
11- 1
.names hlock0_ps tmp29 tmp30 tmp31
0-1 1
11- 1
.names hmastlock_ps tmp31 tmp23 tmp32
0-1 1
11- 1
.names hmastlock_ps tmp30 tmp22 tmp33
0-1 1
11- 1
.names decide_ps tmp32 tmp33 tmp34
0-1 1
11- 1
.names tmp34 tmp35
0 1
.names hmaster0_ps tmp28 tmp35 tmp36
0-1 1
11- 1
.names tmp36 tmp37
0 1
.names stateG3_1_ps one zero tmp38
0-1 1
11- 1
.names stateG3_0_ps tmp38 zero tmp39
0-1 1
11- 1
.names tmp39 tmp40
0 1
.names stateG3_2_ps one tmp40 tmp41
0-1 1
11- 1
.names stateG2_1_ps one tmp41 tmp42
0-1 1
11- 1
.names start_ps one tmp42 tmp43
0-1 1
11- 1
.names hlocked_ps tmp43 one tmp44
0-1 1
11- 1
.names hmastlock_ps tmp44 one tmp45
0-1 1
11- 1
.names stateG3_0_ps one zero tmp46
0-1 1
11- 1
.names tmp46 tmp47
0 1
.names stateG3_2_ps one tmp47 tmp48
0-1 1
11- 1
.names start_ps one tmp48 tmp49
0-1 1
11- 1
.names hlocked_ps tmp49 one tmp50
0-1 1
11- 1
.names hmastlock_ps tmp50 one tmp51
0-1 1
11- 1
.names hlock1_ps tmp45 tmp51 tmp52
0-1 1
11- 1
.names start_ps one tmp41 tmp53
0-1 1
11- 1
.names hlocked_ps tmp53 one tmp54
0-1 1
11- 1
.names hmastlock_ps tmp54 one tmp55
0-1 1
11- 1
.names hbusreq1_ps tmp45 tmp55 tmp56
0-1 1
11- 1
.names decide_ps tmp52 tmp56 tmp57
0-1 1
11- 1
.names hgrant1_ps tmp57 one tmp58
0-1 1
11- 1
.names stateG2_0_ps one tmp41 tmp59
0-1 1
11- 1
.names start_ps one tmp59 tmp60
0-1 1
11- 1
.names hlock0_ps tmp60 tmp49 tmp61
0-1 1
11- 1
.names hlocked_ps tmp61 one tmp62
0-1 1
11- 1
.names hmastlock_ps tmp62 one tmp63
0-1 1
11- 1
.names hbusreq0_ps tmp60 tmp53 tmp64
0-1 1
11- 1
.names hlocked_ps tmp64 one tmp65
0-1 1
11- 1
.names hmastlock_ps tmp65 one tmp66
0-1 1
11- 1
.names decide_ps tmp63 tmp66 tmp67
0-1 1
11- 1
.names hgrant1_ps one tmp67 tmp68
0-1 1
11- 1
.names hmaster0_ps tmp58 tmp68 tmp69
0-1 1
11- 1
.names stateG3_2_ps one zero tmp70
0-1 1
11- 1
.names tmp70 tmp71
0 1
.names stateG2_1_ps one tmp71 tmp72
0-1 1
11- 1
.names start_ps one tmp72 tmp73
0-1 1
11- 1
.names hmastlock_ps tmp73 one tmp74
0-1 1
11- 1
.names start_ps one tmp71 tmp75
0-1 1
11- 1
.names hmastlock_ps tmp75 one tmp76
0-1 1
11- 1
.names hlock1_ps tmp74 tmp76 tmp77
0-1 1
11- 1
.names hbusreq1_ps tmp74 tmp76 tmp78
0-1 1
11- 1
.names decide_ps tmp77 tmp78 tmp79
0-1 1
11- 1
.names decide_ps tmp77 tmp76 tmp80
0-1 1
11- 1
.names hgrant1_ps tmp79 tmp80 tmp81
0-1 1
11- 1
.names stateG2_0_ps one tmp71 tmp82
0-1 1
11- 1
.names start_ps one tmp82 tmp83
0-1 1
11- 1
.names hlock0_ps tmp83 tmp75 tmp84
0-1 1
11- 1
.names hmastlock_ps tmp84 one tmp85
0-1 1
11- 1
.names decide_ps tmp85 tmp76 tmp86
0-1 1
11- 1
.names hbusreq0_ps tmp83 tmp75 tmp87
0-1 1
11- 1
.names hmastlock_ps tmp87 one tmp88
0-1 1
11- 1
.names decide_ps tmp85 tmp88 tmp89
0-1 1
11- 1
.names hgrant1_ps tmp86 tmp89 tmp90
0-1 1
11- 1
.names hmaster0_ps tmp81 tmp90 tmp91
0-1 1
11- 1
.names hready_ps tmp69 tmp91 tmp92
0-1 1
11- 1
.names hlocked_ps tmp87 tmp75 tmp93
0-1 1
11- 1
.names hmastlock_ps tmp93 one tmp94
0-1 1
11- 1
.names decide_ps tmp85 tmp94 tmp95
0-1 1
11- 1
.names hgrant1_ps tmp86 tmp95 tmp96
0-1 1
11- 1
.names hmaster0_ps tmp81 tmp96 tmp97
0-1 1
11- 1
.names hready_ps tmp69 tmp97 tmp98
0-1 1
11- 1
.names jx_1_ps tmp92 tmp98 tmp99
0-1 1
11- 1
.names jx_2_ps tmp92 tmp99 tmp100
0-1 1
11- 1
.names jx_0_ps tmp92 tmp100 tmp101
0-1 1
11- 1
.names tmp101 tmp102
0 1
.names hgrant1_ps one zero tmp103
0-1 1
11- 1
.names hmaster0_ps one zero tmp104
0-1 1
11- 1
.names hready_ps tmp103 tmp104 tmp105
0-1 1
11- 1
.names hlock0_ps one tmp21 tmp106
0-1 1
11- 1
.names decide_ps tmp106 tmp21 tmp107
0-1 1
11- 1
.names hmaster0_ps tmp107 zero tmp108
0-1 1
11- 1
.names jx_1_ps tmp108 one tmp109
0-1 1
11- 1
.names hbusreq1_ps one zero tmp110
0-1 1
11- 1
.names hlock1_ps one tmp110 tmp111
0-1 1
11- 1
.names decide_ps tmp111 tmp110 tmp112
0-1 1
11- 1
.names tmp112 tmp113
0 1
.names hmaster0_ps one tmp113 tmp114
0-1 1
11- 1
.names jx_1_ps one tmp114 tmp115
0-1 1
11- 1
.names jx_2_ps tmp115 one tmp116
0-1 1
11- 1
.names jx_0_ps tmp109 tmp116 tmp117
0-1 1
11- 1
.names tmp117 tmp118
0 1
.names hburst0 one zero tmp119
0-1 1
11- 1
.names hburst1 one tmp119 tmp120
0-1 1
11- 1
.names hbusreq1 tmp120 zero tmp121
0-1 1
11- 1
.names hburst0_ps tmp121 zero tmp122
0-1 1
11- 1
.names tmp38 tmp123
0 1
.names stateG3_0_ps tmp38 tmp123 tmp124
0-1 1
11- 1
.names stateG3_2_ps one tmp124 tmp125
0-1 1
11- 1
.names hburst0 tmp125 zero tmp126
0-1 1
11- 1
.names hburst1 tmp125 tmp126 tmp127
0-1 1
11- 1
.names hbusreq1 tmp127 zero tmp128
0-1 1
11- 1
.names hburst1_ps tmp128 zero tmp129
0-1 1
11- 1
.names hburst0_ps tmp128 tmp129 tmp130
0-1 1
11- 1
.names start_ps tmp122 tmp130 tmp131
0-1 1
11- 1
.names tmp131 tmp132
0 1
.names stateA1_1_ps one tmp132 tmp133
0-1 1
11- 1
.names hburst0_ps one zero tmp134
0-1 1
11- 1
.names tmp125 tmp135
0 1
.names stateG2_1_ps one tmp135 tmp136
0-1 1
11- 1
.names tmp136 tmp137
0 1
.names start_ps tmp134 tmp137 tmp138
0-1 1
11- 1
.names start_ps tmp134 tmp125 tmp139
0-1 1
11- 1
.names stateA1_1_ps tmp138 tmp139 tmp140
0-1 1
11- 1
.names hbusreq0_ps tmp140 zero tmp141
0-1 1
11- 1
.names tmp141 tmp142
0 1
.names hlock0_ps tmp133 tmp142 tmp143
0-1 1
11- 1
.names hlocked_ps tmp143 zero tmp144
0-1 1
11- 1
.names hlocked_ps one zero tmp145
0-1 1
11- 1
.names hmastlock_ps tmp144 tmp145 tmp146
0-1 1
11- 1
.names hlock0_ps one zero tmp147
0-1 1
11- 1
.names start_ps one tmp1 tmp148
0-1 1
11- 1
.names tmp148 tmp149
0 1
.names stateA1_1_ps one tmp149 tmp150
0-1 1
11- 1
.names hlock0_ps tmp150 zero tmp151
0-1 1
11- 1
.names hlocked_ps tmp147 tmp151 tmp152
0-1 1
11- 1
.names stateA1_0_ps one tmp4 tmp153
0-1 1
11- 1
.names hlock0_ps tmp153 zero tmp154
0-1 1
11- 1
.names hlocked_ps one tmp154 tmp155
0-1 1
11- 1
.names hmastlock_ps tmp152 tmp155 tmp156
0-1 1
11- 1
.names hlock0_ps tmp148 one tmp157
0-1 1
11- 1
.names tmp157 tmp158
0 1
.names hlocked_ps tmp147 tmp158 tmp159
0-1 1
11- 1
.names hlock0_ps tmp20 zero tmp160
0-1 1
11- 1
.names hlocked_ps one tmp160 tmp161
0-1 1
11- 1
.names hmastlock_ps tmp159 tmp161 tmp162
0-1 1
11- 1
.names hbusreq1_ps tmp156 tmp162 tmp163
0-1 1
11- 1
.names hlock1_ps tmp146 tmp163 tmp164
0-1 1
11- 1
.names decide_ps tmp164 one tmp165
0-1 1
11- 1
.names tmp147 tmp166
0 1
.names hlocked_ps one tmp166 tmp167
0-1 1
11- 1
.names hbusreq1 one zero tmp168
0-1 1
11- 1
.names tmp168 tmp169
0 1
.names hburst1_ps one tmp169 tmp170
0-1 1
11- 1
.names hburst0_ps one tmp170 tmp171
0-1 1
11- 1
.names start_ps one tmp171 tmp172
0-1 1
11- 1
.names stateA1_1_ps one tmp172 tmp173
0-1 1
11- 1
.names hlock0_ps tmp173 one tmp174
0-1 1
11- 1
.names hlocked_ps one tmp174 tmp175
0-1 1
11- 1
.names hmastlock_ps tmp175 one tmp176
0-1 1
11- 1
.names hbusreq1_ps tmp167 tmp176 tmp177
0-1 1
11- 1
.names hlock1_ps one tmp177 tmp178
0-1 1
11- 1
.names decide_ps tmp178 one tmp179
0-1 1
11- 1
.names tmp179 tmp180
0 1
.names hgrant1_ps tmp165 tmp180 tmp181
0-1 1
11- 1
.names hlocked_ps one tmp147 tmp182
0-1 1
11- 1
.names hlock1_ps tmp145 tmp182 tmp183
0-1 1
11- 1
.names decide_ps tmp183 one tmp184
0-1 1
11- 1
.names stateA1_0_ps one tmp132 tmp185
0-1 1
11- 1
.names hlock0_ps tmp185 one tmp186
0-1 1
11- 1
.names hbusreq0_ps one tmp149 tmp187
0-1 1
11- 1
.names stateA1_0_ps tmp187 tmp149 tmp188
0-1 1
11- 1
.names tmp188 tmp189
0 1
.names hlock0_ps one tmp189 tmp190
0-1 1
11- 1
.names tmp190 tmp191
0 1
.names hlocked_ps tmp186 tmp191 tmp192
0-1 1
11- 1
.names hlocked_ps one tmp153 tmp193
0-1 1
11- 1
.names hmastlock_ps tmp192 tmp193 tmp194
0-1 1
11- 1
.names hbusreq1 tmp125 zero tmp195
0-1 1
11- 1
.names tmp195 tmp196
0 1
.names stateG2_0_ps one tmp196 tmp197
0-1 1
11- 1
.names tmp197 tmp198
0 1
.names start_ps tmp134 tmp198 tmp199
0-1 1
11- 1
.names start_ps tmp134 tmp195 tmp200
0-1 1
11- 1
.names stateA1_0_ps tmp199 tmp200 tmp201
0-1 1
11- 1
.names hlock0_ps tmp201 one tmp202
0-1 1
11- 1
.names hlocked_ps tmp202 one tmp203
0-1 1
11- 1
.names tmp145 tmp204
0 1
.names hmastlock_ps tmp203 tmp204 tmp205
0-1 1
11- 1
.names hbusreq1_ps tmp205 zero tmp206
0-1 1
11- 1
.names tmp206 tmp207
0 1
.names hlock1_ps tmp194 tmp207 tmp208
0-1 1
11- 1
.names decide_ps tmp208 one tmp209
0-1 1
11- 1
.names tmp209 tmp210
0 1
.names hgrant1_ps tmp184 tmp210 tmp211
0-1 1
11- 1
.names hmaster0_ps tmp181 tmp211 tmp212
0-1 1
11- 1
.names stateG3_0_ps one tmp38 tmp213
0-1 1
11- 1
.names tmp213 tmp214
0 1
.names stateG3_2_ps one tmp214 tmp215
0-1 1
11- 1
.names hburst0 tmp215 zero tmp216
0-1 1
11- 1
.names hburst1 tmp215 tmp216 tmp217
0-1 1
11- 1
.names hbusreq1 tmp217 zero tmp218
0-1 1
11- 1
.names hburst1_ps tmp218 zero tmp219
0-1 1
11- 1
.names hburst0_ps tmp218 tmp219 tmp220
0-1 1
11- 1
.names start_ps tmp122 tmp220 tmp221
0-1 1
11- 1
.names tmp221 tmp222
0 1
.names stateA1_1_ps one tmp222 tmp223
0-1 1
11- 1
.names tmp215 tmp224
0 1
.names stateG2_1_ps one tmp224 tmp225
0-1 1
11- 1
.names tmp225 tmp226
0 1
.names start_ps tmp134 tmp226 tmp227
0-1 1
11- 1
.names start_ps tmp134 tmp215 tmp228
0-1 1
11- 1
.names stateA1_1_ps tmp227 tmp228 tmp229
0-1 1
11- 1
.names hbusreq0_ps tmp229 zero tmp230
0-1 1
11- 1
.names tmp230 tmp231
0 1
.names hlock0_ps tmp223 tmp231 tmp232
0-1 1
11- 1
.names hmastlock_ps tmp232 zero tmp233
0-1 1
11- 1
.names hmastlock_ps tmp147 tmp154 tmp234
0-1 1
11- 1
.names hmastlock_ps tmp147 tmp160 tmp235
0-1 1
11- 1
.names hbusreq1_ps tmp234 tmp235 tmp236
0-1 1
11- 1
.names hlock1_ps tmp233 tmp236 tmp237
0-1 1
11- 1
.names decide_ps tmp237 one tmp238
0-1 1
11- 1
.names hmastlock_ps tmp147 zero tmp239
0-1 1
11- 1
.names hbusreq1_ps tmp234 tmp239 tmp240
0-1 1
11- 1
.names hlock1_ps tmp233 tmp240 tmp241
0-1 1
11- 1
.names decide_ps tmp241 zero tmp242
0-1 1
11- 1
.names hgrant1_ps tmp238 tmp242 tmp243
0-1 1
11- 1
.names stateA1_0_ps one tmp222 tmp244
0-1 1
11- 1
.names hlock0_ps tmp244 one tmp245
0-1 1
11- 1
.names stateA1_0_ps tmp21 tmp4 tmp246
0-1 1
11- 1
.names tmp246 tmp247
0 1
.names hlock0_ps one tmp247 tmp248
0-1 1
11- 1
.names tmp248 tmp249
0 1
.names hmastlock_ps tmp245 tmp249 tmp250
0-1 1
11- 1
.names hbusreq1 tmp215 zero tmp251
0-1 1
11- 1
.names tmp251 tmp252
0 1
.names stateG2_0_ps one tmp252 tmp253
0-1 1
11- 1
.names tmp253 tmp254
0 1
.names start_ps tmp134 tmp254 tmp255
0-1 1
11- 1
.names start_ps tmp134 tmp251 tmp256
0-1 1
11- 1
.names stateA1_0_ps tmp255 tmp256 tmp257
0-1 1
11- 1
.names hlock0_ps tmp257 one tmp258
0-1 1
11- 1
.names hmastlock_ps tmp258 one tmp259
0-1 1
11- 1
.names hmastlock_ps one tmp166 tmp260
0-1 1
11- 1
.names tmp260 tmp261
0 1
.names hbusreq1_ps tmp259 tmp261 tmp262
0-1 1
11- 1
.names tmp262 tmp263
0 1
.names hlock1_ps tmp250 tmp263 tmp264
0-1 1
11- 1
.names decide_ps tmp264 zero tmp265
0-1 1
11- 1
.names hbusreq1_ps tmp259 zero tmp266
0-1 1
11- 1
.names tmp266 tmp267
0 1
.names hlock1_ps tmp250 tmp267 tmp268
0-1 1
11- 1
.names decide_ps tmp268 one tmp269
0-1 1
11- 1
.names hgrant1_ps tmp265 tmp269 tmp270
0-1 1
11- 1
.names tmp270 tmp271
0 1
.names hmaster0_ps tmp243 tmp271 tmp272
0-1 1
11- 1
.names hready_ps tmp212 tmp272 tmp273
0-1 1
11- 1
.names tmp153 tmp274
0 1
.names hlock0_ps one tmp274 tmp275
0-1 1
11- 1
.names tmp275 tmp276
0 1
.names hlocked_ps one tmp276 tmp277
0-1 1
11- 1
.names hmastlock_ps tmp192 tmp277 tmp278
0-1 1
11- 1
.names hlock1_ps tmp278 tmp207 tmp279
0-1 1
11- 1
.names decide_ps tmp279 one tmp280
0-1 1
11- 1
.names tmp280 tmp281
0 1
.names hgrant1_ps tmp184 tmp281 tmp282
0-1 1
11- 1
.names hmaster0_ps tmp181 tmp282 tmp283
0-1 1
11- 1
.names hready_ps tmp283 tmp272 tmp284
0-1 1
11- 1
.names tmp284 tmp285
0 1
.names hlock0_ps one tmp142 tmp286
0-1 1
11- 1
.names hlocked_ps tmp286 tmp147 tmp287
0-1 1
11- 1
.names hmastlock_ps tmp287 tmp182 tmp288
0-1 1
11- 1
.names hlock0_ps tmp150 one tmp289
0-1 1
11- 1
.names hlocked_ps one tmp289 tmp290
0-1 1
11- 1
.names hlock0_ps tmp153 one tmp291
0-1 1
11- 1
.names tmp291 tmp292
0 1
.names hlocked_ps one tmp292 tmp293
0-1 1
11- 1
.names tmp293 tmp294
0 1
.names hmastlock_ps tmp290 tmp294 tmp295
0-1 1
11- 1
.names hlock0_ps tmp148 zero tmp296
0-1 1
11- 1
.names tmp296 tmp297
0 1
.names hlocked_ps one tmp297 tmp298
0-1 1
11- 1
.names hlock0_ps tmp20 one tmp299
0-1 1
11- 1
.names tmp299 tmp300
0 1
.names hlocked_ps one tmp300 tmp301
0-1 1
11- 1
.names tmp301 tmp302
0 1
.names hmastlock_ps tmp298 tmp302 tmp303
0-1 1
11- 1
.names hbusreq1_ps tmp295 tmp303 tmp304
0-1 1
11- 1
.names tmp304 tmp305
0 1
.names hlock1_ps tmp288 tmp305 tmp306
0-1 1
11- 1
.names decide_ps tmp306 tmp145 tmp307
0-1 1
11- 1
.names hlock0_ps tmp173 zero tmp308
0-1 1
11- 1
.names hlocked_ps one tmp308 tmp309
0-1 1
11- 1
.names hmastlock_ps tmp309 tmp182 tmp310
0-1 1
11- 1
.names hbusreq1_ps tmp145 tmp310 tmp311
0-1 1
11- 1
.names hlock1_ps tmp182 tmp311 tmp312
0-1 1
11- 1
.names decide_ps tmp312 tmp145 tmp313
0-1 1
11- 1
.names hgrant1_ps tmp307 tmp313 tmp314
0-1 1
11- 1
.names hlock1_ps tmp182 tmp145 tmp315
0-1 1
11- 1
.names decide_ps tmp315 tmp145 tmp316
0-1 1
11- 1
.names hlocked_ps tmp147 tmp190 tmp317
0-1 1
11- 1
.names hlocked_ps one tmp274 tmp318
0-1 1
11- 1
.names hmastlock_ps tmp317 tmp318 tmp319
0-1 1
11- 1
.names hmastlock_ps tmp147 tmp182 tmp320
0-1 1
11- 1
.names tmp320 tmp321
0 1
.names hbusreq1_ps tmp205 tmp321 tmp322
0-1 1
11- 1
.names tmp322 tmp323
0 1
.names hlock1_ps tmp319 tmp323 tmp324
0-1 1
11- 1
.names decide_ps tmp324 tmp145 tmp325
0-1 1
11- 1
.names hgrant1_ps tmp316 tmp325 tmp326
0-1 1
11- 1
.names hmaster0_ps tmp314 tmp326 tmp327
0-1 1
11- 1
.names hlock0_ps one tmp231 tmp328
0-1 1
11- 1
.names hmastlock_ps tmp328 tmp147 tmp329
0-1 1
11- 1
.names hmastlock_ps one tmp291 tmp330
0-1 1
11- 1
.names hmastlock_ps one tmp299 tmp331
0-1 1
11- 1
.names hbusreq1_ps tmp330 tmp331 tmp332
0-1 1
11- 1
.names tmp332 tmp333
0 1
.names hlock1_ps tmp329 tmp333 tmp334
0-1 1
11- 1
.names decide_ps tmp334 tmp145 tmp335
0-1 1
11- 1
.names hbusreq1_ps tmp330 tmp260 tmp336
0-1 1
11- 1
.names tmp336 tmp337
0 1
.names hlock1_ps tmp329 tmp337 tmp338
0-1 1
11- 1
.names hmastlock_ps one tmp204 tmp339
0-1 1
11- 1
.names tmp339 tmp340
0 1
.names decide_ps tmp338 tmp340 tmp341
0-1 1
11- 1
.names hgrant1_ps tmp335 tmp341 tmp342
0-1 1
11- 1
.names hmastlock_ps tmp147 tmp248 tmp343
0-1 1
11- 1
.names tmp239 tmp344
0 1
.names hbusreq1_ps tmp259 tmp344 tmp345
0-1 1
11- 1
.names tmp345 tmp346
0 1
.names hlock1_ps tmp343 tmp346 tmp347
0-1 1
11- 1
.names decide_ps tmp347 tmp340 tmp348
0-1 1
11- 1
.names hbusreq1_ps tmp259 tmp166 tmp349
0-1 1
11- 1
.names tmp349 tmp350
0 1
.names hlock1_ps tmp343 tmp350 tmp351
0-1 1
11- 1
.names decide_ps tmp351 tmp145 tmp352
0-1 1
11- 1
.names hgrant1_ps tmp348 tmp352 tmp353
0-1 1
11- 1
.names hmaster0_ps tmp342 tmp353 tmp354
0-1 1
11- 1
.names hready_ps tmp327 tmp354 tmp355
0-1 1
11- 1
.names stateG2_0_ps one zero tmp356
0-1 1
11- 1
.names tmp356 tmp357
0 1
.names start_ps tmp1 tmp357 tmp358
0-1 1
11- 1
.names hlock0_ps tmp358 one tmp359
0-1 1
11- 1
.names hmastlock_ps tmp359 one tmp360
0-1 1
11- 1
.names start_ps tmp1 one tmp361
0-1 1
11- 1
.names hbusreq0_ps tmp358 tmp361 tmp362
0-1 1
11- 1
.names hmastlock_ps tmp362 one tmp363
0-1 1
11- 1
.names decide_ps tmp360 tmp363 tmp364
0-1 1
11- 1
.names hmaster0_ps one tmp364 tmp365
0-1 1
11- 1
.names tmp365 tmp366
0 1
.names stateG2_1_ps one zero tmp367
0-1 1
11- 1
.names tmp367 tmp368
0 1
.names start_ps tmp1 tmp368 tmp369
0-1 1
11- 1
.names hmastlock_ps tmp369 one tmp370
0-1 1
11- 1
.names hlock1_ps tmp370 one tmp371
0-1 1
11- 1
.names hmastlock_ps tmp361 one tmp372
0-1 1
11- 1
.names hbusreq1_ps tmp370 tmp372 tmp373
0-1 1
11- 1
.names decide_ps tmp371 tmp373 tmp374
0-1 1
11- 1
.names hmaster0_ps tmp374 one tmp375
0-1 1
11- 1
.names tmp375 tmp376
0 1
.names start_ps one tmp368 tmp377
0-1 1
11- 1
.names hmastlock_ps tmp377 one tmp378
0-1 1
11- 1
.names hmaster0_ps tmp378 one tmp379
0-1 1
11- 1
.names jx_1_ps tmp108 tmp379 tmp380
0-1 1
11- 1
.names jx_1_ps one zero tmp381
0-1 1
11- 1
.names jx_0_ps tmp380 tmp381 tmp382
0-1 1
11- 1
.names hbusreq1_ps one tmp378 tmp383
0-1 1
11- 1
.names hlock1_ps tmp378 tmp383 tmp384
0-1 1
11- 1
.names decide_ps tmp384 tmp378 tmp385
0-1 1
11- 1
.names hmaster0_ps tmp385 one tmp386
0-1 1
11- 1
.names tmp386 tmp387
0 1
.names jx_1_ps tmp108 tmp387 tmp388
0-1 1
11- 1
.names stateG3_2_ps one tmp213 tmp389
0-1 1
11- 1
.names tmp389 tmp390
0 1
.names stateG2_1_ps one tmp390 tmp391
0-1 1
11- 1
.names start_ps one tmp391 tmp392
0-1 1
11- 1
.names hmastlock_ps tmp392 one tmp393
0-1 1
11- 1
.names stateG3_2_ps one tmp46 tmp394
0-1 1
11- 1
.names tmp394 tmp395
0 1
.names start_ps one tmp395 tmp396
0-1 1
11- 1
.names hmastlock_ps tmp396 one tmp397
0-1 1
11- 1
.names hlock1_ps tmp393 tmp397 tmp398
0-1 1
11- 1
.names start_ps one tmp390 tmp399
0-1 1
11- 1
.names hmastlock_ps tmp399 one tmp400
0-1 1
11- 1
.names hbusreq1_ps tmp393 tmp400 tmp401
0-1 1
11- 1
.names decide_ps tmp398 tmp401 tmp402
0-1 1
11- 1
.names stateG2_0_ps one tmp390 tmp403
0-1 1
11- 1
.names start_ps one tmp403 tmp404
0-1 1
11- 1
.names hlock0_ps tmp404 tmp396 tmp405
0-1 1
11- 1
.names hmastlock_ps tmp405 one tmp406
0-1 1
11- 1
.names hbusreq0_ps tmp404 tmp399 tmp407
0-1 1
11- 1
.names hmastlock_ps tmp407 one tmp408
0-1 1
11- 1
.names decide_ps tmp406 tmp408 tmp409
0-1 1
11- 1
.names hmaster0_ps tmp402 tmp409 tmp410
0-1 1
11- 1
.names jx_1_ps tmp410 zero tmp411
0-1 1
11- 1
.names start_ps one tmp357 tmp412
0-1 1
11- 1
.names hmastlock_ps tmp412 one tmp413
0-1 1
11- 1
.names hmaster0_ps one tmp413 tmp414
0-1 1
11- 1
.names jx_1_ps tmp410 tmp414 tmp415
0-1 1
11- 1
.names jx_2_ps tmp411 tmp415 tmp416
0-1 1
11- 1
.names jx_0_ps tmp388 tmp416 tmp417
0-1 1
11- 1
.names hbusreq0 tmp168 one tmp418
0-1 1
11- 1
.names hburst1_ps one tmp418 tmp419
0-1 1
11- 1
.names tmp419 tmp420
0 1
.names hburst0_ps one tmp420 tmp421
0-1 1
11- 1
.names hbusreq1 one tmp135 tmp422
0-1 1
11- 1
.names hbusreq0 tmp422 one tmp423
0-1 1
11- 1
.names stateG2_1_ps tmp418 tmp423 tmp424
0-1 1
11- 1
.names tmp424 tmp425
0 1
.names start_ps tmp421 tmp425 tmp426
0-1 1
11- 1
.names hready tmp418 zero tmp427
0-1 1
11- 1
.names hburst0_ps tmp427 tmp419 tmp428
0-1 1
11- 1
.names stateG3_0_ps one tmp123 tmp429
0-1 1
11- 1
.names stateG3_2_ps one tmp429 tmp430
0-1 1
11- 1
.names stateG3_0_ps tmp38 one tmp431
0-1 1
11- 1
.names stateG3_2_ps one tmp431 tmp432
0-1 1
11- 1
.names tmp432 tmp433
0 1
.names hbusreq1 tmp430 tmp433 tmp434
0-1 1
11- 1
.names hbusreq0 tmp434 one tmp435
0-1 1
11- 1
.names hbusreq0 tmp125 tmp195 tmp436
0-1 1
11- 1
.names tmp436 tmp437
0 1
.names hready tmp435 tmp437 tmp438
0-1 1
11- 1
.names hburst1_ps tmp438 tmp423 tmp439
0-1 1
11- 1
.names hburst0_ps tmp438 tmp439 tmp440
0-1 1
11- 1
.names start_ps tmp428 tmp440 tmp441
0-1 1
11- 1
.names tmp441 tmp442
0 1
.names stateA1_1_ps tmp426 tmp442 tmp443
0-1 1
11- 1
.names hburst0_ps one tmp419 tmp444
0-1 1
11- 1
.names stateG2_1_ps tmp418 one tmp445
0-1 1
11- 1
.names start_ps tmp444 tmp445 tmp446
0-1 1
11- 1
.names hbusreq0 tmp430 one tmp447
0-1 1
11- 1
.names hready tmp447 one tmp448
0-1 1
11- 1
.names hburst1_ps tmp448 one tmp449
0-1 1
11- 1
.names hburst0_ps tmp448 tmp449 tmp450
0-1 1
11- 1
.names start_ps tmp444 tmp450 tmp451
0-1 1
11- 1
.names stateA1_1_ps tmp446 tmp451 tmp452
0-1 1
11- 1
.names hbusreq0_ps tmp452 one tmp453
0-1 1
11- 1
.names tmp453 tmp454
0 1
.names hlock0_ps tmp443 tmp454 tmp455
0-1 1
11- 1
.names hlocked_ps tmp455 zero tmp456
0-1 1
11- 1
.names hmastlock_ps tmp456 zero tmp457
0-1 1
11- 1
.names stateA1_1_ps tmp148 one tmp458
0-1 1
11- 1
.names hlock0_ps tmp458 one tmp459
0-1 1
11- 1
.names hlocked_ps one tmp459 tmp460
0-1 1
11- 1
.names hmastlock_ps tmp460 one tmp461
0-1 1
11- 1
.names hbusreq1_ps one tmp461 tmp462
0-1 1
11- 1
.names tmp462 tmp463
0 1
.names hlock1_ps tmp457 tmp463 tmp464
0-1 1
11- 1
.names hbusreq0 tmp432 zero tmp465
0-1 1
11- 1
.names hready tmp465 zero tmp466
0-1 1
11- 1
.names tmp423 tmp467
0 1
.names hburst1_ps tmp466 tmp467 tmp468
0-1 1
11- 1
.names hburst0_ps tmp466 tmp468 tmp469
0-1 1
11- 1
.names start_ps tmp421 tmp469 tmp470
0-1 1
11- 1
.names stateA1_1_ps tmp426 tmp470 tmp471
0-1 1
11- 1
.names hbusreq0_ps tmp471 zero tmp472
0-1 1
11- 1
.names hbusreq0_ps tmp150 one tmp473
0-1 1
11- 1
.names tmp473 tmp474
0 1
.names hlocked_ps tmp472 tmp474 tmp475
0-1 1
11- 1
.names hbusreq0_ps tmp4 one tmp476
0-1 1
11- 1
.names stateA1_0_ps one tmp476 tmp477
0-1 1
11- 1
.names hlocked_ps one tmp477 tmp478
0-1 1
11- 1
.names tmp478 tmp479
0 1
.names hmastlock_ps tmp475 tmp479 tmp480
0-1 1
11- 1
.names hbusreq0 tmp125 zero tmp481
0-1 1
11- 1
.names start_ps tmp134 tmp481 tmp482
0-1 1
11- 1
.names stateA1_1_ps tmp482 tmp470 tmp483
0-1 1
11- 1
.names hbusreq0_ps tmp483 zero tmp484
0-1 1
11- 1
.names stateA1_1_ps one tmp148 tmp485
0-1 1
11- 1
.names hbusreq0_ps tmp485 zero tmp486
0-1 1
11- 1
.names hlocked_ps tmp484 tmp486 tmp487
0-1 1
11- 1
.names hlocked_ps one tmp20 tmp488
0-1 1
11- 1
.names tmp488 tmp489
0 1
.names hmastlock_ps tmp487 tmp489 tmp490
0-1 1
11- 1
.names hbusreq1_ps tmp480 tmp490 tmp491
0-1 1
11- 1
.names decide_ps tmp464 tmp491 tmp492
0-1 1
11- 1
.names hgrant1_ps tmp492 zero tmp493
0-1 1
11- 1
.names hbusreq0 one zero tmp494
0-1 1
11- 1
.names hburst1_ps one tmp494 tmp495
0-1 1
11- 1
.names tmp495 tmp496
0 1
.names hburst0_ps one tmp496 tmp497
0-1 1
11- 1
.names hbusreq0 one tmp196 tmp498
0-1 1
11- 1
.names stateG2_0_ps tmp494 tmp498 tmp499
0-1 1
11- 1
.names tmp499 tmp500
0 1
.names start_ps tmp497 tmp500 tmp501
0-1 1
11- 1
.names hready one zero tmp502
0-1 1
11- 1
.names hburst0_ps tmp502 tmp495 tmp503
0-1 1
11- 1
.names hbusreq1 tmp430 one tmp504
0-1 1
11- 1
.names hready tmp504 tmp196 tmp505
0-1 1
11- 1
.names hburst1_ps tmp505 tmp498 tmp506
0-1 1
11- 1
.names hburst0_ps tmp505 tmp506 tmp507
0-1 1
11- 1
.names start_ps tmp503 tmp507 tmp508
0-1 1
11- 1
.names tmp508 tmp509
0 1
.names stateA1_0_ps tmp501 tmp509 tmp510
0-1 1
11- 1
.names hlock0_ps tmp510 zero tmp511
0-1 1
11- 1
.names hbusreq0_ps one tmp148 tmp512
0-1 1
11- 1
.names stateA1_0_ps tmp512 one tmp513
0-1 1
11- 1
.names hlock0_ps one tmp513 tmp514
0-1 1
11- 1
.names tmp514 tmp515
0 1
.names hlocked_ps tmp511 tmp515 tmp516
0-1 1
11- 1
.names stateA1_0_ps tmp21 one tmp517
0-1 1
11- 1
.names hlock0_ps one tmp517 tmp518
0-1 1
11- 1
.names hlocked_ps one tmp518 tmp519
0-1 1
11- 1
.names tmp519 tmp520
0 1
.names hmastlock_ps tmp516 tmp520 tmp521
0-1 1
11- 1
.names hburst0_ps one tmp495 tmp522
0-1 1
11- 1
.names stateG2_0_ps tmp494 one tmp523
0-1 1
11- 1
.names start_ps tmp522 tmp523 tmp524
0-1 1
11- 1
.names hready tmp504 one tmp525
0-1 1
11- 1
.names hburst1_ps tmp525 one tmp526
0-1 1
11- 1
.names hburst0_ps tmp525 tmp526 tmp527
0-1 1
11- 1
.names start_ps tmp522 tmp527 tmp528
0-1 1
11- 1
.names stateA1_0_ps tmp524 tmp528 tmp529
0-1 1
11- 1
.names hlock0_ps tmp529 one tmp530
0-1 1
11- 1
.names hlocked_ps tmp530 one tmp531
0-1 1
11- 1
.names hmastlock_ps tmp531 one tmp532
0-1 1
11- 1
.names hbusreq1_ps tmp532 one tmp533
0-1 1
11- 1
.names tmp533 tmp534
0 1
.names hlock1_ps tmp521 tmp534 tmp535
0-1 1
11- 1
.names hbusreq0_ps tmp501 tmp200 tmp536
0-1 1
11- 1
.names hbusreq1 tmp432 zero tmp537
0-1 1
11- 1
.names hready tmp537 zero tmp538
0-1 1
11- 1
.names tmp498 tmp539
0 1
.names hburst1_ps tmp538 tmp539 tmp540
0-1 1
11- 1
.names hburst0_ps tmp538 tmp540 tmp541
0-1 1
11- 1
.names start_ps tmp497 tmp541 tmp542
0-1 1
11- 1
.names stateA1_0_ps tmp536 tmp542 tmp543
0-1 1
11- 1
.names stateA1_0_ps tmp21 tmp149 tmp544
0-1 1
11- 1
.names tmp544 tmp545
0 1
.names hlocked_ps tmp543 tmp545 tmp546
0-1 1
11- 1
.names hlocked_ps one tmp246 tmp547
0-1 1
11- 1
.names tmp547 tmp548
0 1
.names hmastlock_ps tmp546 tmp548 tmp549
0-1 1
11- 1
.names hbusreq1_ps tmp549 zero tmp550
0-1 1
11- 1
.names decide_ps tmp535 tmp550 tmp551
0-1 1
11- 1
.names tmp551 tmp552
0 1
.names hgrant1_ps one tmp552 tmp553
0-1 1
11- 1
.names tmp553 tmp554
0 1
.names hmaster0_ps tmp493 tmp554 tmp555
0-1 1
11- 1
.names hbusreq1 one tmp224 tmp556
0-1 1
11- 1
.names hbusreq0 tmp556 one tmp557
0-1 1
11- 1
.names hready tmp423 tmp557 tmp558
0-1 1
11- 1
.names stateG2_1_ps tmp418 tmp558 tmp559
0-1 1
11- 1
.names tmp559 tmp560
0 1
.names start_ps tmp421 tmp560 tmp561
0-1 1
11- 1
.names hbusreq1 tmp41 tmp135 tmp562
0-1 1
11- 1
.names hbusreq0 tmp562 one tmp563
0-1 1
11- 1
.names hbusreq0 tmp215 tmp251 tmp564
0-1 1
11- 1
.names tmp564 tmp565
0 1
.names hready tmp563 tmp565 tmp566
0-1 1
11- 1
.names hburst1_ps tmp566 tmp558 tmp567
0-1 1
11- 1
.names hburst0_ps tmp566 tmp567 tmp568
0-1 1
11- 1
.names start_ps tmp428 tmp568 tmp569
0-1 1
11- 1
.names tmp569 tmp570
0 1
.names stateA1_1_ps tmp561 tmp570 tmp571
0-1 1
11- 1
.names hbusreq1 one tmp40 tmp572
0-1 1
11- 1
.names hbusreq0 tmp572 one tmp573
0-1 1
11- 1
.names hready tmp573 one tmp574
0-1 1
11- 1
.names stateG2_1_ps tmp418 tmp574 tmp575
0-1 1
11- 1
.names start_ps tmp444 tmp575 tmp576
0-1 1
11- 1
.names hbusreq0 tmp41 one tmp577
0-1 1
11- 1
.names hready tmp577 one tmp578
0-1 1
11- 1
.names hburst1_ps tmp578 tmp574 tmp579
0-1 1
11- 1
.names hburst0_ps tmp578 tmp579 tmp580
0-1 1
11- 1
.names start_ps tmp444 tmp580 tmp581
0-1 1
11- 1
.names stateA1_1_ps tmp576 tmp581 tmp582
0-1 1
11- 1
.names hbusreq0_ps tmp582 one tmp583
0-1 1
11- 1
.names tmp583 tmp584
0 1
.names hlock0_ps tmp571 tmp584 tmp585
0-1 1
11- 1
.names hmastlock_ps tmp585 zero tmp586
0-1 1
11- 1
.names hlock1_ps tmp586 zero tmp587
0-1 1
11- 1
.names hready tmp481 zero tmp588
0-1 1
11- 1
.names tmp558 tmp589
0 1
.names hburst1_ps tmp588 tmp589 tmp590
0-1 1
11- 1
.names hburst0_ps tmp588 tmp590 tmp591
0-1 1
11- 1
.names start_ps tmp421 tmp591 tmp592
0-1 1
11- 1
.names stateA1_1_ps tmp561 tmp592 tmp593
0-1 1
11- 1
.names hbusreq0_ps tmp593 zero tmp594
0-1 1
11- 1
.names hlocked_ps tmp594 zero tmp595
0-1 1
11- 1
.names hmastlock_ps tmp595 tmp479 tmp596
0-1 1
11- 1
.names hbusreq0 tmp215 zero tmp597
0-1 1
11- 1
.names hready tmp481 tmp597 tmp598
0-1 1
11- 1
.names start_ps tmp134 tmp598 tmp599
0-1 1
11- 1
.names stateA1_1_ps tmp599 tmp592 tmp600
0-1 1
11- 1
.names hbusreq0_ps tmp600 zero tmp601
0-1 1
11- 1
.names hlocked_ps tmp601 zero tmp602
0-1 1
11- 1
.names stateA1_1_ps tmp502 one tmp603
0-1 1
11- 1
.names hbusreq0_ps tmp603 one tmp604
0-1 1
11- 1
.names hlocked_ps tmp604 tmp20 tmp605
0-1 1
11- 1
.names tmp605 tmp606
0 1
.names hmastlock_ps tmp602 tmp606 tmp607
0-1 1
11- 1
.names hbusreq1_ps tmp596 tmp607 tmp608
0-1 1
11- 1
.names decide_ps tmp587 tmp608 tmp609
0-1 1
11- 1
.names decide_ps tmp587 zero tmp610
0-1 1
11- 1
.names hgrant1_ps tmp609 tmp610 tmp611
0-1 1
11- 1
.names hbusreq0 one tmp252 tmp612
0-1 1
11- 1
.names hready tmp498 tmp612 tmp613
0-1 1
11- 1
.names stateG2_0_ps tmp494 tmp613 tmp614
0-1 1
11- 1
.names tmp614 tmp615
0 1
.names start_ps tmp497 tmp615 tmp616
0-1 1
11- 1
.names hbusreq1 tmp41 one tmp617
0-1 1
11- 1
.names hready tmp617 tmp252 tmp618
0-1 1
11- 1
.names hburst1_ps tmp618 tmp613 tmp619
0-1 1
11- 1
.names hburst0_ps tmp618 tmp619 tmp620
0-1 1
11- 1
.names start_ps tmp503 tmp620 tmp621
0-1 1
11- 1
.names tmp621 tmp622
0 1
.names stateA1_0_ps tmp616 tmp622 tmp623
0-1 1
11- 1
.names hlock0_ps tmp623 zero tmp624
0-1 1
11- 1
.names hmastlock_ps tmp624 zero tmp625
0-1 1
11- 1
.names hbusreq1 tmp39 zero tmp626
0-1 1
11- 1
.names tmp626 tmp627
0 1
.names hbusreq0 one tmp627 tmp628
0-1 1
11- 1
.names hready tmp628 one tmp629
0-1 1
11- 1
.names stateG2_0_ps tmp494 tmp629 tmp630
0-1 1
11- 1
.names start_ps tmp522 tmp630 tmp631
0-1 1
11- 1
.names hready tmp617 one tmp632
0-1 1
11- 1
.names hburst1_ps tmp632 tmp629 tmp633
0-1 1
11- 1
.names hburst0_ps tmp632 tmp633 tmp634
0-1 1
11- 1
.names start_ps tmp522 tmp634 tmp635
0-1 1
11- 1
.names stateA1_0_ps tmp631 tmp635 tmp636
0-1 1
11- 1
.names hlock0_ps tmp636 one tmp637
0-1 1
11- 1
.names hmastlock_ps tmp637 one tmp638
0-1 1
11- 1
.names hbusreq1_ps tmp638 one tmp639
0-1 1
11- 1
.names tmp639 tmp640
0 1
.names hlock1_ps tmp625 tmp640 tmp641
0-1 1
11- 1
.names decide_ps tmp641 zero tmp642
0-1 1
11- 1
.names hready tmp195 tmp251 tmp643
0-1 1
11- 1
.names start_ps tmp134 tmp643 tmp644
0-1 1
11- 1
.names hbusreq0_ps tmp616 tmp644 tmp645
0-1 1
11- 1
.names hready tmp195 zero tmp646
0-1 1
11- 1
.names tmp613 tmp647
0 1
.names hburst1_ps tmp646 tmp647 tmp648
0-1 1
11- 1
.names hburst0_ps tmp646 tmp648 tmp649
0-1 1
11- 1
.names start_ps tmp497 tmp649 tmp650
0-1 1
11- 1
.names stateA1_0_ps tmp645 tmp650 tmp651
0-1 1
11- 1
.names hlocked_ps tmp651 zero tmp652
0-1 1
11- 1
.names hbusreq0_ps one tmp502 tmp653
0-1 1
11- 1
.names stateA1_0_ps tmp653 one tmp654
0-1 1
11- 1
.names hlocked_ps tmp654 tmp246 tmp655
0-1 1
11- 1
.names tmp655 tmp656
0 1
.names hmastlock_ps tmp652 tmp656 tmp657
0-1 1
11- 1
.names hbusreq1_ps tmp657 zero tmp658
0-1 1
11- 1
.names decide_ps tmp641 tmp658 tmp659
0-1 1
11- 1
.names hgrant1_ps tmp642 tmp659 tmp660
0-1 1
11- 1
.names hmaster0_ps tmp611 tmp660 tmp661
0-1 1
11- 1
.names hready_ps tmp555 tmp661 tmp662
0-1 1
11- 1
.names hmastlock_ps one zero tmp663
0-1 1
11- 1
.names hready_ps tmp145 tmp663 tmp664
0-1 1
11- 1
.names tmp0 tmp665
0 1
.names hburst0_ps one tmp665 tmp666
0-1 1
11- 1
.names stateG2_1_ps one tmp125 tmp667
0-1 1
11- 1
.names start_ps tmp666 tmp667 tmp668
0-1 1
11- 1
.names hlocked_ps tmp668 one tmp669
0-1 1
11- 1
.names hmastlock_ps tmp669 one tmp670
0-1 1
11- 1
.names start_ps tmp666 tmp125 tmp671
0-1 1
11- 1
.names hlocked_ps tmp671 one tmp672
0-1 1
11- 1
.names hmastlock_ps tmp672 one tmp673
0-1 1
11- 1
.names hbusreq1_ps tmp670 tmp673 tmp674
0-1 1
11- 1
.names decide_ps tmp670 tmp674 tmp675
0-1 1
11- 1
.names hgrant1_ps tmp675 one tmp676
0-1 1
11- 1
.names stateG2_0_ps one tmp125 tmp677
0-1 1
11- 1
.names start_ps tmp666 tmp677 tmp678
0-1 1
11- 1
.names stateA1_0_ps tmp678 tmp671 tmp679
0-1 1
11- 1
.names hlocked_ps tmp679 one tmp680
0-1 1
11- 1
.names hmastlock_ps tmp680 one tmp681
0-1 1
11- 1
.names hbusreq0_ps tmp678 tmp139 tmp682
0-1 1
11- 1
.names stateA1_0_ps tmp682 tmp671 tmp683
0-1 1
11- 1
.names hlocked_ps tmp683 one tmp684
0-1 1
11- 1
.names hmastlock_ps tmp684 one tmp685
0-1 1
11- 1
.names decide_ps tmp681 tmp685 tmp686
0-1 1
11- 1
.names hgrant1_ps one tmp686 tmp687
0-1 1
11- 1
.names hmaster0_ps tmp676 tmp687 tmp688
0-1 1
11- 1
.names stateG3_2_ps one tmp123 tmp689
0-1 1
11- 1
.names stateG2_1_ps one tmp689 tmp690
0-1 1
11- 1
.names start_ps one tmp690 tmp691
0-1 1
11- 1
.names hmastlock_ps tmp691 one tmp692
0-1 1
11- 1
.names hlocked_ps tmp691 one tmp693
0-1 1
11- 1
.names hmastlock_ps tmp693 one tmp694
0-1 1
11- 1
.names start_ps one tmp689 tmp695
0-1 1
11- 1
.names hlocked_ps tmp695 one tmp696
0-1 1
11- 1
.names hmastlock_ps tmp696 one tmp697
0-1 1
11- 1
.names hbusreq1_ps tmp694 tmp697 tmp698
0-1 1
11- 1
.names decide_ps tmp692 tmp698 tmp699
0-1 1
11- 1
.names decide_ps tmp692 one tmp700
0-1 1
11- 1
.names hgrant1_ps tmp699 tmp700 tmp701
0-1 1
11- 1
.names stateG2_0_ps one tmp689 tmp702
0-1 1
11- 1
.names start_ps one tmp702 tmp703
0-1 1
11- 1
.names stateA1_0_ps tmp703 tmp695 tmp704
0-1 1
11- 1
.names hmastlock_ps tmp704 one tmp705
0-1 1
11- 1
.names decide_ps tmp705 one tmp706
0-1 1
11- 1
.names hbusreq0_ps tmp703 tmp695 tmp707
0-1 1
11- 1
.names stateA1_0_ps tmp707 tmp695 tmp708
0-1 1
11- 1
.names hlocked_ps tmp708 one tmp709
0-1 1
11- 1
.names hmastlock_ps tmp709 one tmp710
0-1 1
11- 1
.names decide_ps tmp705 tmp710 tmp711
0-1 1
11- 1
.names hgrant1_ps tmp706 tmp711 tmp712
0-1 1
11- 1
.names hmaster0_ps tmp701 tmp712 tmp713
0-1 1
11- 1
.names hready_ps tmp688 tmp713 tmp714
0-1 1
11- 1
.names stateA1_1_ps tmp139 tmp671 tmp715
0-1 1
11- 1
.names hlocked_ps tmp715 one tmp716
0-1 1
11- 1
.names hmastlock_ps tmp716 one tmp717
0-1 1
11- 1
.names hbusreq1_ps tmp670 tmp717 tmp718
0-1 1
11- 1
.names decide_ps tmp670 tmp718 tmp719
0-1 1
11- 1
.names hgrant1_ps tmp719 one tmp720
0-1 1
11- 1
.names hmaster0_ps tmp720 tmp687 tmp721
0-1 1
11- 1
.names hready_ps tmp721 tmp713 tmp722
0-1 1
11- 1
.names jx_1_ps tmp714 tmp722 tmp723
0-1 1
11- 1
.names jx_0_ps tmp723 tmp714 tmp724
0-1 1
11- 1
.names tmp724 tmp725
0 1
.names stateG2_1_ps one tmp430 tmp726
0-1 1
11- 1
.names start_ps one tmp726 tmp727
0-1 1
11- 1
.names hlocked_ps tmp727 one tmp728
0-1 1
11- 1
.names hmastlock_ps tmp728 one tmp729
0-1 1
11- 1
.names start_ps one tmp430 tmp730
0-1 1
11- 1
.names hlocked_ps tmp730 one tmp731
0-1 1
11- 1
.names hmastlock_ps tmp731 one tmp732
0-1 1
11- 1
.names hbusreq1_ps tmp729 tmp732 tmp733
0-1 1
11- 1
.names decide_ps tmp729 tmp733 tmp734
0-1 1
11- 1
.names hgrant1_ps tmp734 one tmp735
0-1 1
11- 1
.names stateG2_0_ps one tmp430 tmp736
0-1 1
11- 1
.names start_ps one tmp736 tmp737
0-1 1
11- 1
.names stateA1_0_ps tmp737 tmp730 tmp738
0-1 1
11- 1
.names hlocked_ps tmp738 one tmp739
0-1 1
11- 1
.names hmastlock_ps tmp739 one tmp740
0-1 1
11- 1
.names hbusreq0_ps tmp737 tmp730 tmp741
0-1 1
11- 1
.names stateA1_0_ps tmp741 tmp730 tmp742
0-1 1
11- 1
.names hlocked_ps tmp742 one tmp743
0-1 1
11- 1
.names hmastlock_ps tmp743 one tmp744
0-1 1
11- 1
.names decide_ps tmp740 tmp744 tmp745
0-1 1
11- 1
.names hgrant1_ps one tmp745 tmp746
0-1 1
11- 1
.names hmaster0_ps tmp735 tmp746 tmp747
0-1 1
11- 1
.names stateG2_1_ps one tmp48 tmp748
0-1 1
11- 1
.names start_ps tmp666 tmp748 tmp749
0-1 1
11- 1
.names hmastlock_ps tmp749 one tmp750
0-1 1
11- 1
.names hlocked_ps tmp749 one tmp751
0-1 1
11- 1
.names hmastlock_ps tmp751 one tmp752
0-1 1
11- 1
.names start_ps tmp666 tmp48 tmp753
0-1 1
11- 1
.names hlocked_ps tmp753 one tmp754
0-1 1
11- 1
.names hmastlock_ps tmp754 one tmp755
0-1 1
11- 1
.names hbusreq1_ps tmp752 tmp755 tmp756
0-1 1
11- 1
.names decide_ps tmp750 tmp756 tmp757
0-1 1
11- 1
.names decide_ps tmp750 one tmp758
0-1 1
11- 1
.names hgrant1_ps tmp757 tmp758 tmp759
0-1 1
11- 1
.names stateG2_0_ps one tmp48 tmp760
0-1 1
11- 1
.names start_ps tmp666 tmp760 tmp761
0-1 1
11- 1
.names stateA1_0_ps tmp761 tmp753 tmp762
0-1 1
11- 1
.names hmastlock_ps tmp762 one tmp763
0-1 1
11- 1
.names decide_ps tmp763 one tmp764
0-1 1
11- 1
.names start_ps tmp134 tmp48 tmp765
0-1 1
11- 1
.names hbusreq0_ps tmp761 tmp765 tmp766
0-1 1
11- 1
.names stateA1_0_ps tmp766 tmp753 tmp767
0-1 1
11- 1
.names hlocked_ps tmp767 one tmp768
0-1 1
11- 1
.names hmastlock_ps tmp768 one tmp769
0-1 1
11- 1
.names decide_ps tmp763 tmp769 tmp770
0-1 1
11- 1
.names hgrant1_ps tmp764 tmp770 tmp771
0-1 1
11- 1
.names hmaster0_ps tmp759 tmp771 tmp772
0-1 1
11- 1
.names hready_ps tmp747 tmp772 tmp773
0-1 1
11- 1
.names stateA1_1_ps tmp765 tmp753 tmp774
0-1 1
11- 1
.names hlocked_ps tmp774 one tmp775
0-1 1
11- 1
.names hmastlock_ps tmp775 one tmp776
0-1 1
11- 1
.names hbusreq1_ps tmp752 tmp776 tmp777
0-1 1
11- 1
.names decide_ps tmp750 tmp777 tmp778
0-1 1
11- 1
.names hgrant1_ps tmp778 tmp758 tmp779
0-1 1
11- 1
.names hmaster0_ps tmp779 tmp771 tmp780
0-1 1
11- 1
.names hready_ps tmp747 tmp780 tmp781
0-1 1
11- 1
.names jx_1_ps tmp773 tmp781 tmp782
0-1 1
11- 1
.names jx_0_ps tmp782 tmp773 tmp783
0-1 1
11- 1
.names tmp783 tmp784
0 1
.names hgrant1_ps one tmp112 tmp785
0-1 1
11- 1
.names tmp785 tmp786
0 1
.names hmastlock_ps tmp145 tmp204 tmp787
0-1 1
11- 1
.names hgrant1_ps tmp787 zero tmp788
0-1 1
11- 1
.names tmp787 tmp789
0 1
.names hgrant1_ps one tmp789 tmp790
0-1 1
11- 1
.names tmp790 tmp791
0 1
.names hmaster0_ps tmp788 tmp791 tmp792
0-1 1
11- 1
.names hready_ps tmp792 one tmp793
0-1 1
11- 1
.names tmp793 tmp794
0 1
.names tmp105 hmaster0
1 1
.names tmp664 hmastlock
1 1
.names tmp794 start
1 1
.names tmp662 decide
1 1
.names tmp355 hlocked
1 1
.names tmp285 hgrant0
1 1
.names tmp273 hgrant1
1 1
.names tmp37 stateA1_0
1 1
.names tmp19 stateA1_1
1 1
.names tmp366 stateG2_0
1 1
.names tmp376 stateG2_1
1 1
.names tmp784 stateG3_0
1 1
.names tmp725 stateG3_1
1 1
.names tmp102 stateG3_2
1 1
.names tmp786 stateG10_1
1 1
.names tmp417 jx_0
1 1
.names tmp382 jx_1
1 1
.names tmp118 jx_2
1 1
.names one
1
.names one zero
0 1
.latch hready hready_ps 0
.latch hbusreq0 hbusreq0_ps 0
.latch hlock0 hlock0_ps 0
.latch hbusreq1 hbusreq1_ps 0
.latch hlock1 hlock1_ps 0
.latch hburst0 hburst0_ps 0
.latch hburst1 hburst1_ps 0
.latch tmp105 hmaster0_ps 0
.latch tmp664 hmastlock_ps 0
.latch tmp794 start_ps 1
.latch tmp662 decide_ps 1
.latch tmp355 hlocked_ps 0
.latch tmp285 hgrant0_ps 1
.latch tmp273 hgrant1_ps 0
.latch tmp37 stateA1_0_ps 0
.latch tmp19 stateA1_1_ps 0
.latch tmp366 stateG2_0_ps 0
.latch tmp376 stateG2_1_ps 0
.latch tmp784 stateG3_0_ps 0
.latch tmp725 stateG3_1_ps 0
.latch tmp102 stateG3_2_ps 0
.latch tmp786 stateG10_1_ps 0
.latch tmp417 jx_0_ps 0
.latch tmp382 jx_1_ps 0
.latch tmp118 jx_2_ps 0
.end


# ---------------------------------------------------------------------------
# This file was automatically synthesized with Marduk.
# Information on the synthesis process is displayed below.
# ---------------------------------------------------------------------------
# 
# WARNING: No mode specified! Using 'cofactor' as default!
# WARNING: No language specified! Using 'blif' as default!
# ------------------------------------------------------
# Synthesize ../specs/unrealizable/xml/amba_2.xml to ./out0.v
# Start time: Tue May 17 13:32:55 2016
# 
#  Dynamic reordering 					True
#  Reordering method for dynamic reordering 		SIFT
#  Reordering method for forced reordering 		SIFT_CONV
#  Reorder BDD after reading configuration 		True
#  Reorder BDD after generating output functions  	True
#  Kill strategy and reorder afterwards   		False
#  One-hot encoding of jx vars				False
#  Transfer functions to new DD manager and reorder 	False
#  Generate functions according to
#  Baneres, Cortadella, Kishinevsky (DAC'04)		False
# 
#  Timing Information:
#    Specification read within			    0.03 seconds
#    First reordering of bdd takes 		    0.00 seconds
#    Compute winning region within 		    0.43 seconds
#    Compute strategy within 			    1.13 seconds
# 
# Strategy Characterization:
# (computed in    0.34 seconds)
# Defined:  13.81%
# Fixed:	    0.87%
# DC:	   91.47%
# Non-DC:	    7.67%
# 
#    Compute output functions within 		    0.56 seconds
#    Second reordering of bdd takes 		    0.39 seconds
#    Code generation takes 			    0.03 seconds
# 
#    Results in needed overall time of		    2.59 seconds 
# 
#    Overall wall clock time			    2.59 seconds
# 
#  BDD-Size Information:
#    Size of Winning Region: 		        336 bdd-nodes
#    Size of rho1 is 			      53590 bdd-nodes
#    Size of rho2 is 			      30025 bdd-nodes
#    Size of rho3 is 			      64974 bdd-nodes
# ------------------------------------------------------
#                 FINISHED synthesis!
# ------------------------------------------------------

