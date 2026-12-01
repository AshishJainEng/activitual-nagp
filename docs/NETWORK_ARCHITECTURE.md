# Activityual Network Architecture

## AWS 3-Tier Architecture

```text
                         Internet Users
                              |
                              v
                     Amazon CloudFront
                   (Static SvelteKit UI)
                              |
                   OAC for private S3 origin
                              |
                              v
                    Amazon S3 Bucket
                  (frontend static files)

                          HTTPS / /api/*
                              |
                              v
+----------------------------------------------------------------------------------+
|                                  AWS VPC (10.0.0.0/16)                           |
|                                                                                  |
|  PUBLIC SUBNETS (10.0.0.0/24, 10.0.1.0/24)                                      |
|  +-------------------------------+  +---------------------------------------+   |
|  | Internet Gateway              |  | NAT Gateway                            |   |
|  | Public route 0.0.0.0/0        |  | Private-app/subnet outbound internet  |   |
|  |                               |  |                                       |   |
|  | Application Load Balancer     |  +---------------------------------------+   |
|  | ALB-SG: 80/443 from 0.0.0.0/0 |                                                  |
|  | /api/auth/*       -> 8081     |                                                  |
|  | /api/activities/* -> 8082     |                                                  |
|  | /api/tracking/*   -> 8083     |                                                  |
|  | /api/analytics/*  -> 8084     |                                                  |
|  | /api/events/*     -> 8084     |                                                  |
|  | /api/recommendations/* ->8085 |                                                  |
|  +---------------+---------------+                                                  |
|                  |                                                                   |
|                  v                                                                   |
|  PRIVATE APPLICATION SUBNETS (10.0.10.0/24, 10.0.11.0/24)                         |
|  ECS-SG: ingress 8081-8085 from ALB-SG; egress to RDS/AWS/DNS                     |
|  +--------------------------------------------------------------------------+    |
|  | ECS Fargate Cluster                                                     |    |
|  | +------------+ +----------------+ +----------------+ +---------+ +-----+ |    |
|  | | auth 8081  | | activity 8082  | | tracking 8083  | | ana 8084| | rec | |    |
|  | | RDS secret | | RDS secret    | | RDS + EventBus | | DynamoDB| | DDB | |    |
|  | +------------+ +----------------+ +--------+-------+ +---------+ +-----+ |    |
|  +---------------------------------------------|----------------------------+    |
|                                                |                                   |
|             NAT outbound                        v                                   |
|  INTERNET   <- NAT <- private app tier       EventBridge custom bus                |
|                                                 activityual-event-bus               |
|                                                  source + detail-type                 |
|                                                        |                           |
|                                                        v                           |
|                                                  AWS Lambda                         |
|                                                Java 21 Analytics                    |
|                                                com.activityual.analytics            |
|                                                .lambda.AnalyticsLambdaHandler       |
|                                                     |         |                      |
|                                                     v         v                      |
|                                                DynamoDB   Recommendation ECS        |
|                                                Analytics  Sync endpoint            |
|                                                                                  |
|  PRIVATE DATA SUBNETS (10.0.20.0/24, 10.0.21.0/24)                               |
|  RDS-SG: ingress TCP/3306 only from ECS-SG                                        |
|  +----------------+  +----------------+  +----------------+                       |
|  | auth RDS      |  | activity RDS   |  | tracking RDS   |                       |
|  | activityual_  |  | activityual_  |  | activityual_   |                       |
|  | auth          |  | activity      |  | tracking       |                       |
|  +----------------+  +----------------+  +----------------+                       |
|  Multi-AZ, MySQL 8.0, private endpoint only, port 3306                           |
+----------------------------------------------------------------------------------+

Cross-cutting AWS services:
  Secrets Manager: activityual/app-secrets (DB username/password/JWT secret)
  CloudWatch: ECS/Lambda logs, ALB metrics, dashboard, 4XX/5XX and latency alarms
  IAM: ECS execution role, ECS task role, Lambda execution role
  ECR: private repositories for all five service images
  DynamoDB: ActivityAnalytics; ActivityRecommendations; partition key userId (S)

Network ACL summary:
  Public NACL: allow HTTP 80, HTTPS 443, ephemeral return traffic.
  Private App NACL: allow ports 8081-8085 and ephemeral traffic from inside the VPC.
  Private Data NACL: allow MySQL 3306 from the VPC and ephemeral return traffic.
```

## Mermaid Architecture Diagram

```mermaid
flowchart TB
    user[Internet Users]

    subgraph Edge[Content and API Edge]
        cf[Amazon CloudFront]
        s3[Amazon S3<br/>SvelteKit static build]
        waf[Optional AWS WAF]
    end

    subgraph VPC[AWS VPC 10.0.0.0/16]
        subgraph Public[Public Subnets AZ-A and AZ-B]
            igw[Internet Gateway]
            nat[NAT Gateway]
            alb[Application Load Balancer<br/>ALB Security Group]
        end

        subgraph App[Private Application Subnets AZ-A and AZ-B]
            ecs[ECS Fargate Cluster<br/>ECS Security Group]
            auth[auth-service :8081]
            activity[activity-service :8082]
            tracking[tracking-service :8083]
            analytics[analytics-service :8084]
            recommendation[recommendation-service :8085]
            lambda[AWS Lambda Java 21<br/>AnalyticsLambdaHandler]
            bus[EventBridge<br/>activityual-event-bus]
        end

        subgraph Data[Private Data Subnets AZ-A and AZ-B]
            rdsAuth[(RDS MySQL 8.0<br/>activityual_auth)]
            rdsActivity[(RDS MySQL 8.0<br/>activityual_activity)]
            rdsTracking[(RDS MySQL 8.0<br/>activityual_tracking)]
            rdsSG[RDS Security Group<br/>3306 from ECS only]
        end
    end

    subgraph AWSManaged[AWS Managed Services]
        dynamoAnalytics[(DynamoDB ActivityAnalytics<br/>partition key userId)]
        dynamoRecommendations[(DynamoDB ActivityRecommendations<br/>partition key userId)]
        secrets[Secrets Manager<br/>activityual/app-secrets]
        ecr[Amazon ECR<br/>Five private repositories]
        logs[CloudWatch Logs, Metrics and Alarms]
    end

    user -->|HTTPS| cf
    cf -->|OAC| s3
    cf -->|/api/*| alb
    igw --> alb

    alb -->|/api/auth/*| auth
    alb -->|/api/activities/*| activity
    alb -->|/api/tracking/*| tracking
    alb -->|/api/analytics/* /api/events/*| analytics
    alb -->|/api/recommendations/*| recommendation

    auth --> rdsAuth
    activity --> rdsActivity
    tracking --> rdsTracking

    tracking -->|Put ActivityCompleted event| bus
    bus -->|Invoke rule| lambda
    lambda --> dynamoAnalytics
    lambda -->|HTTP sync| recommendation

    analytics --> dynamoAnalytics
    recommendation --> dynamoRecommendations

    ecs --> secrets
    ecs --> ecr
    ecs --> logs
    lambda --> logs

    ecs -.->|Outbound package/DNS access| nat
    nat -.-> igw

    rdsSG -. controls .- rdsAuth
    rdsSG -. controls .- rdsActivity
    rdsSG -. controls .- rdsTracking
```

## Request and Event Flows

### 1. Browser/API flow

1. CloudFront serves the SvelteKit static application from S3 using Origin Access Control.
2. Browser API calls use `/api/*` and the CloudFront API cache behavior forwards traffic to the public ALB.
3. The ALB listener uses HTTP port 80 and forwards each path to an ECS Fargate target group on its container port.
4. ECS tasks run in private application subnets and have no public IP address.
5. The three RDS MySQL instances accept TCP 3306 only from the ECS security group.

### 2. Activity-completed event flow

1. The tracking service saves a log in `activityual_tracking`.
2. `EventBridgePublisher` sends an envelope to the `activityual-event-bus` custom bus.
3. The EventBridge rule matches:
   - `source = ["com.activityual.tracking"]`
   - `detail-type = ["ActivityCompleted"]`
4. Lambda runs `AnalyticsLambdaHandler::handleRequest` using Java 21.
5. Lambda stores analytics in `ActivityAnalytics` and synchronizes the generated recommendation with the recommendation service.
6. The recommendation service persists it in `ActivityRecommendations`.

## Security Boundary Summary

| Boundary | Controls |
| :--- | :--- |
| Internet to CloudFront | Viewer TLS and optional edge policy/WAF |
| Internet to ALB | ALB security group permits TCP 80/443; listeners route only known `/api/*` paths |
| ALB to ECS | ECS security group permits TCP 8081-8085 only from the ALB security group |
| ECS to RDS | RDS security group permits TCP 3306 only from the ECS security group |
| ECS to AWS APIs | ECS task IAM role permits DynamoDB, EventBridge, Secrets Manager and CloudWatch operations |
| Lambda | Lambda execution role permits DynamoDB and CloudWatch logging |
| NACL private app | Allows service ports and ephemeral responses |
| NACL private data | Allows MySQL 3306 and ephemeral responses |
| Secrets | Database credentials and JWT secret are stored in Secrets Manager, not in container environment variables |

## Subnet and Routing Table Summary

| Tier | Subnets | Internet access | Primary resources |
| :--- | :--- | :--- | :--- |
| Public | 10.0.0.0/24, 10.0.1.0/24 | Internet Gateway; NAT Gateway | ALB, NAT Gateway |
| Private application | 10.0.10.0/24, 10.0.11.0/24 | Outbound through NAT; no public IP | ECS tasks, Lambda when attached |
| Private data | 10.0.20.0/24, 10.0.21.0/24 | No direct internet route | RDS MySQL instances |

This layout separates edge, application compute, and database tiers while allowing cross-tier traffic only through explicitly scoped security groups.
