package com.marcellino.safekid

import kotlin.math.min


class DecisionTree(
    private val maxDepth: Int = 10,
    private val minSamplesSplit: Int = 5,
    private val maxFeatures: Int = 3,
    private val depth: Int = 0
) {

    private var featureIndex: Int = -1
    private var threshold: Float = 0f

    private var left: DecisionTree? = null
    private var right: DecisionTree? = null

    private var label: Int = -1

    private val featureCount = 8

    /*
        Class weight berdasarkan dataset final SafeKid

        Risk 0 = 506 data
        Risk 1 = 485 data
        Risk 2 = 1662 data

        Weight:
        0 = 1.75
        1 = 1.82
        2 = 0.53
     */
    private val classWeights = mapOf(
        0 to 1.75f,
        1 to 1.82f,
        2 to 0.53f
    )


    fun train(data: List<DataLatih>) {

        if (data.isEmpty()) return


        if (
            depth >= maxDepth ||
            data.size < minSamplesSplit ||
            isPure(data)
        ) {

            label = majorityLabel(data)
            return
        }


        val split = findBestSplit(data)


        if (split == null) {

            label = majorityLabel(data)
            return
        }


        featureIndex = split.feature
        threshold = split.threshold


        val leftData = data.filter {

            getValue(it, featureIndex) <= threshold

        }


        val rightData = data.filter {

            getValue(it, featureIndex) > threshold

        }


        if (
            leftData.isEmpty() ||
            rightData.isEmpty()
        ) {

            label = majorityLabel(data)
            return
        }

        left = DecisionTree(
            maxDepth = maxDepth,
            minSamplesSplit = minSamplesSplit,
            maxFeatures = maxFeatures,
            depth = depth + 1
        )


        right = DecisionTree(
            maxDepth = maxDepth,
            minSamplesSplit = minSamplesSplit,
            maxFeatures = maxFeatures,
            depth = depth + 1
        )


        left?.train(leftData)

        right?.train(rightData)
    }


    fun predict(data: DataLatih): Int {


        if (label != -1) {

            return label

        }


        val nextNode = if (
            getValue(data, featureIndex) <= threshold
        ) {

            left

        } else {

            right

        }


        return nextNode?.predict(data) ?: -1
    }

    private fun findBestSplit(
        data: List<DataLatih>
    ): Split? {


        var bestGini = Float.MAX_VALUE

        var bestFeature = -1

        var bestThreshold = 0f



        val selectedFeatures =
            (0 until featureCount)
                .shuffled(RandomConfig.rng)
                .take(
                    min(
                        maxFeatures.coerceAtLeast(1),
                        featureCount
                    )
                )



        for (feature in selectedFeatures) {


            val values = data
                .map {
                    getValue(it, feature)
                }
                .distinct()
                .sorted()



            for (index in 0 until values.size - 1) {


                val candidateThreshold =
                    (
                            values[index] +
                                    values[index + 1]
                            ) / 2f



                val leftData = data.filter {

                    getValue(
                        it,
                        feature
                    ) <= candidateThreshold

                }



                val rightData = data.filter {

                    getValue(
                        it,
                        feature
                    ) > candidateThreshold

                }



                if (
                    leftData.isEmpty() ||
                    rightData.isEmpty()
                ) continue



                val candidateGini =
                    weightedGini(
                        leftData,
                        rightData
                    )



                if (
                    candidateGini < bestGini
                ) {

                    bestGini = candidateGini

                    bestFeature = feature

                    bestThreshold =
                        candidateThreshold
                }
            }
        }

        return if (bestFeature == -1) {

            null

        } else {

            Split(
                bestFeature,
                bestThreshold
            )

        }
    }

    private fun weightedGini(
        leftData: List<DataLatih>,
        rightData: List<DataLatih>
    ): Float {


        val total =
            leftData.size + rightData.size

        return (
                leftData.size.toFloat() / total
                ) * gini(leftData) +

                (
                        rightData.size.toFloat() / total
                        ) * gini(rightData)
    }





    private fun gini(
        data: List<DataLatih>
    ): Float {


        val totalWeight =
            data.sumOf {

                (
                        classWeights[it.label]
                            ?: 1f
                        ).toDouble()

            }.toFloat()

        if (totalWeight == 0f) {

            return 0f

        }

        val classWeightCount =
            mutableMapOf<Int, Float>()

        data.forEach {


            val weight =
                classWeights[it.label]
                    ?: 1f



            classWeightCount[it.label] =
                (
                        classWeightCount[it.label]
                            ?: 0f
                        ) + weight

        }

        var impurity = 1f

        classWeightCount.values.forEach {


            val probability =
                it / totalWeight


            impurity -=
                probability * probability

        }

        return impurity
    }

    private fun majorityLabel(
        data: List<DataLatih>
    ): Int {


        val score =
            mutableMapOf<Int, Float>()

        data.forEach {


            val weight =
                classWeights[it.label]
                    ?: 1f

            score[it.label] =
                (
                        score[it.label]
                            ?: 0f
                        ) + weight

        }

        return score
            .maxByOrNull {
                it.value
            }
            ?.key
            ?: -1
    }

    private fun getValue(
        data: DataLatih,
        index: Int
    ): Float {


        return when(index) {


            0 -> data.age

            1 -> data.dailyUsageHours

            2 -> data.sleepHours

            3 -> data.screenTimeBeforeBed

            4 -> data.phoneChecksPerDay

            5 -> data.timeOnSocialMedia

            6 -> data.timeOnGaming

            7 -> data.timeOnEducation


            else -> 0f
        }
    }





    private fun isPure(
        data: List<DataLatih>
    ): Boolean {


        return data
            .map {
                it.label
            }
            .distinct()
            .size == 1
    }

    fun toSnapshot(): TreeNodeSnapshot {


        return TreeNodeSnapshot(

            featureIndex = featureIndex,

            threshold = threshold,

            label = label,

            left = left?.toSnapshot(),

            right = right?.toSnapshot()

        )
    }





    companion object {


        fun fromSnapshot(
            snapshot: TreeNodeSnapshot,
            maxDepth: Int,
            minSamplesSplit: Int,
            maxFeatures: Int,
            depth: Int = 0
        ): DecisionTree {


            val tree =
                DecisionTree(

                    maxDepth = maxDepth,

                    minSamplesSplit = minSamplesSplit,

                    maxFeatures = maxFeatures,

                    depth = depth

                )



            tree.featureIndex =
                snapshot.featureIndex


            tree.threshold =
                snapshot.threshold


            tree.label =
                snapshot.label



            tree.left =
                snapshot.left?.let {


                    fromSnapshot(

                        snapshot = it,

                        maxDepth = maxDepth,

                        minSamplesSplit = minSamplesSplit,

                        maxFeatures = maxFeatures,

                        depth = depth + 1

                    )

                }



            tree.right =
                snapshot.right?.let {


                    fromSnapshot(

                        snapshot = it,

                        maxDepth = maxDepth,

                        minSamplesSplit = minSamplesSplit,

                        maxFeatures = maxFeatures,

                        depth = depth + 1

                    )

                }



            return tree
        }
    }


    private data class Split(

        val feature: Int,

        val threshold: Float

    )
}