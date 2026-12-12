# AWS storage notes

S3 is object storage. It is used for backups, static websites and data lakes. S3 Standard-IA is for data accessed rarely but needed quickly. S3 Glacier is for archives.

EBS is block storage attached to one EC2 instance in one Availability Zone. Use snapshots to back it up.

EFS is a managed NFS file system. It can be mounted by many EC2 instances at the same time across Availability Zones.

# AWS compute notes

Lambda runs code without servers and is billed per request and duration. It has a 15 minute maximum run time.

ECS runs Docker containers. Fargate is the serverless option, so you do not manage EC2 instances.
