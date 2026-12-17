import Foundation
import HealthKit

enum HealthWriter {
    static func objects(_ record:HealthRecord)throws -> ([HKObject],Set<HKSampleType>){
            var objects=[HKObject]()
            var types=Set<HKSampleType>()
            switch record {
            case .steps(let s):
                try s.validate()
                guard let type=HKQuantityType.quantityType(forIdentifier:.stepCount) else {throw StepSession.ValidationError.invalidSession}
                let start=Date(timeIntervalSince1970:Double(s.start)),end=Date(timeIntervalSince1970:Double(s.end))
                let metadata:[String:Any]=[HKMetadataKeySyncIdentifier:s.id.uuidString,HKMetadataKeySyncVersion:1]
                objects.append(HKQuantitySample(type:type,quantity:HKQuantity(unit:.count(),doubleValue:Double(s.steps)),start:start,end:end,metadata:metadata))
                types.insert(type)
                if let kind=s.workout {
                    let activity:HKWorkoutActivityType=kind == "walking" ? .walking : kind == "running" ? .running : .other
                    let distance=s.distanceMeters.map { HKQuantity(unit:.meter(),doubleValue:Double($0)) }
                    let workout=HKWorkout(activityType:activity,start:start,end:end,duration:Double(s.duration),totalEnergyBurned:nil,totalDistance:distance,metadata:[HKMetadataKeySyncIdentifier:s.id.uuidString+"-workout",HKMetadataKeySyncVersion:1])
                    objects.append(workout);types.insert(HKObjectType.workoutType())
                    if let distance=distance,let distanceType=HKQuantityType.quantityType(forIdentifier:.distanceWalkingRunning) {
                        objects.append(HKQuantitySample(type:distanceType,quantity:distance,start:start,end:end,metadata:[HKMetadataKeySyncIdentifier:s.id.uuidString+"-distance",HKMetadataKeySyncVersion:1]))
                        types.insert(distanceType)
                    }
                }
            case .interval(let s):
                try s.validate()
                let start=Date(timeIntervalSince1970:Double(s.start)),end=Date(timeIntervalSince1970:Double(s.end))
                let metadata:[String:Any]=[HKMetadataKeySyncIdentifier:s.id.uuidString,HKMetadataKeySyncVersion:1]
                if s.kind=="sleep"{
                    guard let type=HKCategoryType.categoryType(forIdentifier:.sleepAnalysis) else{throw StepSession.ValidationError.invalidSession}
                    objects.append(HKCategorySample(type:type,value:HKCategoryValueSleepAnalysis.asleepUnspecified.rawValue,start:start,end:end,metadata:metadata));types.insert(type)
                }else{
                    let activity:HKWorkoutActivityType=s.workout=="cycling" ? .cycling : .traditionalStrengthTraining
                    objects.append(HKWorkout(activityType:activity,start:start,end:end,duration:Double(s.duration),totalEnergyBurned:nil,totalDistance:nil,metadata:metadata));types.insert(HKObjectType.workoutType())
                }
            case .heart(let s):
                try s.validate()
                guard let type=HKQuantityType.quantityType(forIdentifier:.heartRate) else {throw StepSession.ValidationError.invalidSession}
                let time=Date(timeIntervalSince1970:Double(s.time))
                let unit=HKUnit.count().unitDivided(by:HKUnit.minute())
                objects.append(HKQuantitySample(type:type,quantity:HKQuantity(unit:unit,doubleValue:Double(s.bpm)),start:time,end:time,metadata:[HKMetadataKeySyncIdentifier:s.id.uuidString,HKMetadataKeySyncVersion:1]))
                types.insert(type)
            }

        return (objects,types)
    }
    static func allTypes()->Set<HKSampleType>{
        var result:Set<HKSampleType>=[HKObjectType.workoutType()]
        for identifier:HKQuantityTypeIdentifier in [.stepCount,.heartRate,.distanceWalkingRunning]{
            if let type=HKQuantityType.quantityType(forIdentifier:identifier){result.insert(type)}
        }
        if let sleep=HKCategoryType.categoryType(forIdentifier:.sleepAnalysis){result.insert(sleep)}
        return result
    }
    static func write(_ record:HealthRecord,store:HKHealthStore,requestPermission:Bool)async throws{
        guard HKHealthStore.isHealthDataAvailable() else{throw StepSession.ValidationError.invalidSession}
        let (objects,types)=try objects(record)
        if requestPermission{try await store.requestAuthorization(toShare:types,read:[])}
        guard types.allSatisfy({store.authorizationStatus(for:$0) == .sharingAuthorized}) else{throw StepSession.ValidationError.invalidSession}
        try await store.save(objects)
    }
}
