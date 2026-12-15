package com.yosrhammami.socialclub.domain.usecase

import com.yosrhammami.socialclub.domain.model.Person
import javax.inject.Inject
import kotlinx.coroutines.delay

class MockGenerateIcebreakerUseCase @Inject constructor() : GenerateIcebreakerUseCase {

    override suspend fun invoke(person: Person): String {
        delay(1000) // simulate network latency, so the Loading state is visible
        return "Ask ${person.fullName} what's the best thing about living in ${person.city} — " +
            "you might just find your next travel destination."
    }
}
